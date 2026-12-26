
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
                synchronized (this) {
                    runtimes.remove(id);
                }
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

        BallDto dto = recorder.record(
                matchId,
                rt.inningsId,
                rt.inningsNumber,
                d,
                rt.names.get(d.strikerId()),
                rt.names.get(d.bowlerId())
        );

        rt.state.apply(d); // only AFTER the database accepted the ball

        if (rt.state.isFinished()) {
            recorder.completeInnings(rt.inningsId, rt.state.endReason());
        }

        return dto;
    }

    // ------------------------------------------------------------------
    // Setup
    // ------------------------------------------------------------------

    private Runtime load(String matchId) {

        Match m = matchRepo.findById(matchId)
                .orElseThrow(() -> new IllegalStateException("Unknown match " + matchId));

        if (m.getFormat() == MatchFormat.TEST) {
            throw new IllegalStateException("TEST matches are not supported by the simulator");
        }

        List<MatchPlayer> squad =
                matchPlayerRepo.findByMatchIdOrderByBattingOrderAsc(matchId);

        List<MatchPlayer> one = squad.stream()
                .filter(p -> p.getTeamName().equals(m.getTeamOne()))
                .toList();

        List<MatchPlayer> two = squad.stream()
                .filter(p -> p.getTeamName().equals(m.getTeamTwo()))
                .toList();

        if (one.size() < 2 || two.size() < 2) {
            throw new IllegalStateException(
                    "Match " + matchId + " needs players in match_players for both teams"
            );
        }

        Runtime rt = new Runtime();

        rt.match = m;
        rt.matchId = matchId;
        rt.maxOvers = m.getFormat() == MatchFormat.ODI ? 50 : 20;

        rt.orderOne = one.stream()
                .map(MatchPlayer::getPlayerId)
                .toList();

        rt.orderTwo = two.stream()
                .map(MatchPlayer::getPlayerId)
                .toList();

        rt.bowlersOne = pickBowlers(one);
        rt.bowlersTwo = pickBowlers(two);

        rt.names = playerRepo.findAllById(
                        squad.stream()
                                .map(MatchPlayer::getPlayerId)
                                .toList()
                )
                .stream()
                .collect(Collectors.toMap(
                        Player::getId,
                        Player::getPlayerName
                ));

        return rt;
    }

    /** Five bowlers: the lowest-order bowlers and all-rounders. */
    private List<Long> pickBowlers(List<MatchPlayer> team) {

        List<MatchPlayer> byOrderDesc = team.stream()
                .sorted(
                        Comparator.comparingInt(MatchPlayer::getBattingOrder).reversed()
                )
                .toList();

        List<Long> bowlers = new ArrayList<>();

        for (MatchPlayer p : byOrderDesc) {

            String role = p.getPlayingRole();

            if (bowlers.size() < 5
                    && ("Bowler".equalsIgnoreCase(role)
                    || "All-rounder".equalsIgnoreCase(role))) {

                bowlers.add(p.getPlayerId());
            }
        }

        for (MatchPlayer p : byOrderDesc) {

            if (bowlers.size() < 5
                    && !bowlers.contains(p.getPlayerId())
                    && !"Wicketkeeper".equalsIgnoreCase(p.getPlayingRole())) {

                bowlers.add(p.getPlayerId());
            }
        }

        return bowlers;
    }

    // ------------------------------------------------------------------
    // Innings
    // ------------------------------------------------------------------

    /** Resume a live innings after restart, or start the next innings. */
    private void ensureLiveInnings(Runtime rt) {

        if (rt.state != null) {

            if (!rt.state.isFinished()) {
                return;
            }

            recorder.completeInnings(rt.inningsId, rt.state.endReason());
        }

        Optional<MatchInnings> latest =
                inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc(
                        rt.matchId
                );

        // Resume an existing LIVE innings after application restart.
        if (rt.state == null
                && latest.isPresent()
                && latest.get().getStatus() == InningsStatus.LIVE) {

            MatchInnings in = latest.get();

            InningsState st = newState(
                    rt,
                    in.getCycleNumber(),
                    in.getInningsNumber()
            );

            for (Ball b : ballRepo.findByInningsIdOrderBySeqAsc(in.getId())) {
                st.apply(toDelivery(b));
            }

            rt.state = st;
            rt.inningsId = in.getId();
            rt.cycleNumber = in.getCycleNumber();
            rt.inningsNumber = in.getInningsNumber();

            if (!st.isFinished()) {
                log.info(
                        "[{}] resumed cycle {} innings {} at {}/{} after {} legal balls",
                        rt.matchId,
                        rt.cycleNumber,
                        rt.inningsNumber,
                        st.runs(),
                        st.wickets(),
                        st.legalBalls()
                );

                return;
            }

            recorder.completeInnings(in.getId(), st.endReason());
        }

        // Determine the next cycle and innings.
        int cycleNumber;
        int inningsNumber;

        if (latest.isEmpty()) {

            cycleNumber = 1;
            inningsNumber = 1;

        } else if (latest.get().getInningsNumber() == 1) {

            cycleNumber = latest.get().getCycleNumber();
            inningsNumber = 2;

        } else {

            cycleNumber = latest.get().getCycleNumber() + 1;
            inningsNumber = 1;
        }

        boolean teamOneBats = teamOneBats(cycleNumber, inningsNumber);

        MatchInnings created = recorder.startInnings(
                rt.matchId,
                cycleNumber,
                inningsNumber,
                teamOneBats ? rt.match.getTeamOne() : rt.match.getTeamTwo(),
                teamOneBats ? rt.match.getTeamTwo() : rt.match.getTeamOne(),
                rt.maxOvers,
                targetFor(rt, cycleNumber, inningsNumber)
        );

        rt.state = newState(rt, cycleNumber, inningsNumber);
        rt.inningsId = created.getId();
        rt.cycleNumber = cycleNumber;
        rt.inningsNumber = inningsNumber;

        log.info(
                "[{}] cycle {} innings {} started: {} batting{}",
                rt.matchId,
                cycleNumber,
                inningsNumber,
                created.getBattingTeam(),
                rt.state.target() == null ? "" : ", target " + rt.state.target()
        );
    }

    private InningsState newState(
            Runtime rt,
            int cycleNumber,
            int inningsNumber
    ) {

        boolean teamOneBats = teamOneBats(cycleNumber, inningsNumber);

        return new InningsState(
                teamOneBats ? rt.orderOne : rt.orderTwo,
                teamOneBats ? rt.bowlersTwo : rt.bowlersOne,
                rt.maxOvers,
                targetFor(rt, cycleNumber, inningsNumber)
        );
    }

    /** Cycle 1: team one bats first. Cycle 2: team two bats first, and so on. */
    private boolean teamOneBats(int cycleNumber, int inningsNumber) {

        boolean teamOneFirstInThisCycle = cycleNumber % 2 == 1;
        boolean firstInningsOfCycle = inningsNumber == 1;

        return firstInningsOfCycle == teamOneFirstInThisCycle;
    }

    /** Innings 2 chases the total from innings 1 of the same cycle. */
    private Integer targetFor(
            Runtime rt,
            int cycleNumber,
            int inningsNumber
    ) {

        if (inningsNumber == 1) {
            return null;
        }

        return inningsRepo
                .findByMatchIdAndCycleNumberAndInningsNumber(
                        rt.matchId,
                        cycleNumber,
                        1
                )
                .map(i -> i.getTotalRuns() + 1)
                .orElse(null);
    }

    // ------------------------------------------------------------------
    // Delivery reconstruction
    // ------------------------------------------------------------------

    private Delivery toDelivery(Ball b) {

        return new Delivery(
                b.getOverNumber(),
                b.getBallNumber(),
                b.getStrikerId(),
                b.getNonStrikerId(),
                b.getBowlerId(),
                b.getBatsmanRuns(),
                b.getExtras(),
                b.getExtraType(),
                b.isLegalDelivery(),
                b.isWicket(),
                b.getWicketType(),
                b.getPlayerOutId()
        );
    }

    /** In-memory working state of one running match. */
    private static class Runtime {

        String matchId;
        Match match;

        int maxOvers;

        List<Long> orderOne;
        List<Long> orderTwo;

        List<Long> bowlersOne;
        List<Long> bowlersTwo;

        Map<Long, String> names;

        InningsState state;

        long inningsId;

        int cycleNumber;
        int inningsNumber;
    }
}
