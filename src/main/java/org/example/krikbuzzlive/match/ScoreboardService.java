package org.example.krikbuzzlive.match;

import lombok.RequiredArgsConstructor;
import org.example.krikbuzzlive.match.engine.ScoreboardMath;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ScoreboardService {

    private final MatchRepository matchRepo;
    private final MatchInningsRepository inningsRepo;
    private final MatchSequenceRepository sequenceRepo;

    @Transactional(readOnly = true)
    public Scoreboard current(String matchId) {
        Match m = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found"));
        long lastSeq = sequenceRepo.findById(matchId).map(MatchSequence::getLastSeq).orElse(0L);

        MatchInnings in = inningsRepo.findTopByMatchIdOrderByInningsNumberDesc(matchId).orElse(null);
        if (in == null) {
            return new Scoreboard(matchId, m.getTeamOne(), m.getTeamTwo(), 0, 0, m.getTeamOne(), m.getTeamTwo(),
                    0, 0, 0, "0.0", 0.0, null, null, null, InningsStatus.NOT_STARTED.name(), null, lastSeq);
        }

        int maxOvers = in.getMaxOvers() == null ? 20 : in.getMaxOvers();
        boolean live = in.getStatus() == InningsStatus.LIVE;
        return new Scoreboard(matchId, m.getTeamOne(), m.getTeamTwo(),
                in.getInningsNumber(), ((in.getInningsNumber() - 1) % 2) + 1,
                in.getBattingTeam(), in.getBowlingTeam(),
                in.getTotalRuns(), in.getWickets(), in.getLegalBalls(),
                ScoreboardMath.overs(in.getLegalBalls()),
                ScoreboardMath.runRate(in.getTotalRuns(), in.getLegalBalls()),
                in.getTargetRuns(),
                live ? ScoreboardMath.requiredRate(in.getTargetRuns(), in.getTotalRuns(), in.getLegalBalls(), maxOvers) : null,
                maxOvers, in.getStatus().name(), resultText(in), lastSeq);
    }

    /** Only a finished chase has a result. */
    private String resultText(MatchInnings in) {
        if (in.getStatus() != InningsStatus.COMPLETED || in.getInningsNumber() % 2 != 0) return null;
        MatchInnings first = inningsRepo.findByMatchIdAndInningsNumber(in.getMatchId(), in.getInningsNumber() - 1)
                .orElse(null);
        if (first == null) return null;
        if (in.getTotalRuns() > first.getTotalRuns()) {
            return in.getBattingTeam() + " won by " + (10 - in.getWickets()) + " wickets";
        }
        if (in.getTotalRuns() == first.getTotalRuns()) return "Match tied";
        return first.getBattingTeam() + " won by " + (first.getTotalRuns() - in.getTotalRuns()) + " runs";
    }
}
