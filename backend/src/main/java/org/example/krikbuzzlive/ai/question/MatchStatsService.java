package org.example.krikbuzzlive.ai.question;

import lombok.RequiredArgsConstructor;
import org.example.krikbuzzlive.match.Ball;
import org.example.krikbuzzlive.match.BallRepository;
import org.example.krikbuzzlive.match.Match;
import org.example.krikbuzzlive.match.MatchInnings;
import org.example.krikbuzzlive.match.MatchInningsRepository;
import org.example.krikbuzzlive.match.MatchRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MatchStatsService {

    private final MatchRepository matchRepository;
    private final MatchInningsRepository inningsRepository;
    private final BallRepository ballRepository;

    public String getMatchFacts(String matchId) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"
                ));

        StringBuilder facts = new StringBuilder();

        facts.append("MATCH INFORMATION\n");
        facts.append("Match ID: ").append(match.getId()).append("\n");
        facts.append("Team One: ").append(match.getTeamOne()).append("\n");
        facts.append("Team Two: ").append(match.getTeamTwo()).append("\n");
        facts.append("Venue: ").append(match.getVenue()).append("\n");
        facts.append("Format: ").append(match.getFormat()).append("\n");
        facts.append("Match Status: ").append(match.getStatus()).append("\n");

        MatchInnings innings = inningsRepository
                .findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc(matchId)
                .orElse(null);

        if (innings == null) {
            facts.append("\nNo innings data is available yet.");
            return facts.toString();
        }

        int completedOvers = innings.getLegalBalls() / 6;
        int remainingBalls = innings.getLegalBalls() % 6;

        facts.append("\nCURRENT INNINGS\n");
        facts.append("Cycle: ").append(innings.getCycleNumber()).append("\n");
        facts.append("Innings Number: ").append(innings.getInningsNumber()).append("\n");
        facts.append("Batting Team: ").append(innings.getBattingTeam()).append("\n");
        facts.append("Bowling Team: ").append(innings.getBowlingTeam()).append("\n");
        facts.append("Runs: ").append(innings.getTotalRuns()).append("\n");
        facts.append("Wickets: ").append(innings.getWickets()).append("\n");
        facts.append("Overs: ")
                .append(completedOvers)
                .append(".")
                .append(remainingBalls)
                .append("\n");

        facts.append("Innings Status: ").append(innings.getStatus()).append("\n");
        facts.append("Maximum Overs: ").append(innings.getMaxOvers()).append("\n");
        facts.append("Target Runs: ").append(innings.getTargetRuns()).append("\n");

        List<Ball> balls =
                ballRepository.findByInningsIdOrderBySeqAsc(innings.getId());

        if (balls.isEmpty()) {
            facts.append("\nNo deliveries have been recorded in this innings.");
            return facts.toString();
        }

        Ball latestBall = balls.get(balls.size() - 1);

        facts.append("\nLATEST DELIVERY\n");
        facts.append("Striker: ").append(latestBall.getStrikerName()).append("\n");
        facts.append("Bowler: ").append(latestBall.getBowlerName()).append("\n");
        facts.append("Batsman Runs: ").append(latestBall.getBatsmanRuns()).append("\n");
        facts.append("Extras: ").append(latestBall.getExtras()).append("\n");
        facts.append("Total Runs: ").append(latestBall.getTotalRuns()).append("\n");
        facts.append("Wicket: ").append(latestBall.isWicket()).append("\n");

        if (latestBall.isWicket()) {
            facts.append("Wicket Type: ")
                    .append(latestBall.getWicketType())
                    .append("\n");
        }

        facts.append("\nRECENT DELIVERIES (oldest to newest)\n");

        int start = Math.max(0, balls.size() - 12);

        String recentBalls = balls.subList(start, balls.size())
                .stream()
                .map(ball -> String.format(
                        "Over %d, ball %d: %s scored %d batsman runs, "
                                + "%d extras, %d total runs, wicket=%s",
                        ball.getOverNumber() + 1,
                        ball.getBallNumber(),
                        ball.getStrikerName(),
                        ball.getBatsmanRuns(),
                        ball.getExtras(),
                        ball.getTotalRuns(),
                        ball.isWicket()
                ))
                .collect(Collectors.joining("\n"));

        facts.append(recentBalls);

        return facts.toString();
    }
}