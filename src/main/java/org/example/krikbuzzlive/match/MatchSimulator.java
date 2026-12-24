package org.example.krikbuzzlive.match;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.krikbuzzlive.match.engine.Delivery;
import org.example.krikbuzzlive.match.engine.InningsState;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * The "fake match". Every tick it bowls exactly ONE ball in each configured match, forever.
 * No match id is hard-coded: ids come from app.simulator.match-ids.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MatchSimulator {

    private final MatchRepository matchRepo;
    private final MatchPlayerRepository matchPlayerRepo;
    private final PlayerRepository playerRepo;
    private final MatchInningsRepository inningsRepo;
    private final BallRepository ballRepo;
    private final BallRecorder recorder;

    @Value("${app.simulator.enabled:true}")
    private boolean enabled;

    @Value("${app.simulator.match-ids:demo}")
    private List<String> matchIds;

    private final Random rnd = new Random();
    private final Map<String, Runtime> runtimes = new HashMap<>();

    /** Slightly under 3 s so the "a ball at least every 3 seconds" rule always holds. */
    @Scheduled(fixedRateString = "${app.simulator.tick-ms:2500}")
    public void tick() {
        if (!enabled) return;
        for (String id : matchIds) {
            try {
                advance(id);
            } catch (Exception e) {
                log.error("Simulator failed for match {}: {}", id, e.toString());
                synchronized (this) { runtimes.remove(id); }   // state is rebuilt from the database next tick
            }
        }
    }

    /** Bowl one ball. Also used by POST /simulate. */
    public synchronized BallDto advance(String matchId) {
        Runtime rt = runtimes.get(matchId);
        if (rt == null) {
            rt = load(matchId);
            runtimes.put(matchId, rt);
        }
        ensureLiveInnings(rt);

        Delivery d = rt.state.generate(rnd);
        BallDto dto = recorder.record(matchId, rt.inningsId, rt.inningsNumber, d,
                rt.names.get(d.strikerId()), rt.names.get(d.bowlerId()));
        rt.state.apply(d);                       // only AFTER the database accepted the ball

        if (rt.state.isFinished()) {
            recorder.completeInnings(rt.inningsId, rt.state.endReason());
        }
        return dto;
    }

    // ------------------------------------------------------------------ setup

    private Runtime load(String matchId) {
        Match m = matchRepo.findById(matchId)
                .orElseThrow(() -> new IllegalStateException("Unknown match " + matchId));
        if (m.getFormat() == MatchFormat.TEST) {
            throw new IllegalStateException("TEST matches are not supported by the simulator");
        }
        List<MatchPlayer> squad = matchPlayerRepo.findByMatchIdOrderByBattingOrderAsc(matchId);
        List<MatchPlayer> one = squad.stream().filter(p -> p.getTeamName().equals(m.getTeamOne())).toList();
        List<MatchPlayer> two = squad.stream().filter(p -> p.getTeamName().equals(m.getTeamTwo())).toList();
        if (one.size() < 2 || two.size() < 2) {
            throw new IllegalStateException("Match " + matchId + " needs players in match_players for both teams");
        }
        Runtime rt = new Runtime();
        rt.match = m;
        rt.matchId = matchId;
        rt.maxOvers = m.getFormat() == MatchFormat.ODI ? 50 : 20;
        rt.orderOne = one.stream().map(MatchPlayer::getPlayerId).toList();
        rt.orderTwo = two.stream().map(MatchPlayer::getPlayerId).toList();
        rt.bowlersOne = pickBowlers(one);
        rt.bowlersTwo = pickBowlers(two);
        rt.names = playerRepo.findAllById(squad.stream().map(MatchPlayer::getPlayerId).toList()).stream()
                .collect(Collectors.toMap(Player::getId, Player::getPlayerName));
        return rt;
    }

    /** Five bowlers: the lowest-order bowlers and all-rounders. Rotating them gives 4 overs each in a T20. */
    private List<Long> pickBowlers(List<MatchPlayer> team) {
        List<MatchPlayer> byOrderDesc = team.stream()
                .sorted(Comparator.comparingInt(MatchPlayer::getBattingOrder).reversed())
                .toList();
        List<Long> bowlers = new ArrayList<>();
        for (MatchPlayer p : byOrderDesc) {
            String role = p.getPlayingRole();
            if (bowlers.size() < 5 && ("Bowler".equalsIgnoreCase(role) || "All-rounder".equalsIgnoreCase(role))) {
                bowlers.add(p.getPlayerId());
            }
        }
        for (MatchPlayer p : byOrderDesc) {            // pad if the squad has fewer than 5 bowlers
            if (bowlers.size() < 5 && !bowlers.contains(p.getPlayerId())
                    && !"Wicketkeeper".equalsIgnoreCase(p.getPlayingRole())) {
                bowlers.add(p.getPlayerId());
            }
        }
        return bowlers;
    }

    // ---------------------------------------------------------------- innings

    /** Makes sure rt.state is a live, unfinished innings: resume one after a restart, or start the next. */
    private void ensureLiveInnings(Runtime rt) {
        if (rt.state != null) {
            if (!rt.state.isFinished()) return;
            recorder.completeInnings(rt.inningsId, rt.state.endReason());   // no-op if already done
        }

        Optional<MatchInnings> latest = inningsRepo.findTopByMatchIdOrderByInningsNumberDesc(rt.matchId);

        // after a restart: continue the innings that was in progress
        if (rt.state == null && latest.isPresent() && latest.get().getStatus() == InningsStatus.LIVE) {
            MatchInnings in = latest.get();
            InningsState st = newState(rt, in.getInningsNumber());
            for (Ball b : ballRepo.findByInningsIdOrderBySeqAsc(in.getId())) {
                st.apply(toDelivery(b));            // replay = rebuild
            }
            rt.state = st;
            rt.inningsId = in.getId();
            rt.inningsNumber = in.getInningsNumber();
            if (!st.isFinished()) {
                log.info("[{}] resumed innings {} at {}/{} after {} legal balls",
                        rt.matchId, rt.inningsNumber, st.runs(), st.wickets(), st.legalBalls());
                return;
            }
            recorder.completeInnings(in.getId(), st.endReason());
        }

        int number = latest.map(i -> i.getInningsNumber() + 1).orElse(1);
        boolean teamOneBats = teamOneBats(number);
        MatchInnings created = recorder.startInnings(rt.matchId, number,
                teamOneBats ? rt.match.getTeamOne() : rt.match.getTeamTwo(),
                teamOneBats ? rt.match.getTeamTwo() : rt.match.getTeamOne(),
                rt.maxOvers, targetFor(rt, number));
        rt.state = newState(rt, number);
        rt.inningsId = created.getId();
        rt.inningsNumber = number;
        log.info("[{}] innings {} started: {} batting{}", rt.matchId, number, created.getBattingTeam(),
                rt.state.target() == null ? "" : ", target " + rt.state.target());
    }

    private InningsState newState(Runtime rt, int number) {
        boolean teamOneBats = teamOneBats(number);
        return new InningsState(teamOneBats ? rt.orderOne : rt.orderTwo,
                teamOneBats ? rt.bowlersTwo : rt.bowlersOne,
                rt.maxOvers, targetFor(rt, number));
    }

    /** Game 1: team one bats first. Game 2: team two bats first. And so on, forever. */
    private boolean teamOneBats(int inningsNumber) {
        boolean teamOneFirstInThisGame = ((inningsNumber - 1) / 2) % 2 == 0;
        boolean firstInningsOfGame = inningsNumber % 2 == 1;
        return firstInningsOfGame == teamOneFirstInThisGame;
    }

    /** Even innings are chases: target = the previous innings' total + 1. */
    private Integer targetFor(Runtime rt, int inningsNumber) {
        if (inningsNumber % 2 == 1) return null;
        return inningsRepo.findByMatchIdAndInningsNumber(rt.matchId, inningsNumber - 1)
                .map(i -> i.getTotalRuns() + 1).orElse(null);
    }

    private Delivery toDelivery(Ball b) {
        return new Delivery(b.getOverNumber(), b.getBallNumber(), b.getStrikerId(), b.getNonStrikerId(),
                b.getBowlerId(), b.getBatsmanRuns(), b.getExtras(), b.getExtraType(), b.isLegalDelivery(),
                b.isWicket(), b.getWicketType(), b.getPlayerOutId());
    }

    /** In-memory working state of one running match. Rebuildable from the database at any time. */
    private static class Runtime {
        String matchId;
        Match match;
        int maxOvers;
        List<Long> orderOne, orderTwo, bowlersOne, bowlersTwo;
        Map<Long, String> names;
        InningsState state;
        long inningsId;
        int inningsNumber;
    }
}
