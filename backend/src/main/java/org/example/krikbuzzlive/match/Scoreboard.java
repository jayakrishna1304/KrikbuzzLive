
package org.example.krikbuzzlive.match;

public record Scoreboard(
        String matchId,
        String teamOne,
        String teamTwo,
        int cycleNumber,
        int inningsNumber,
        int innings,
        String battingTeam,
        String bowlingTeam,
        int runs,
        int wickets,
        int legalBalls,
        String overs,
        double runRate,
        Integer target,
        Double requiredRate,
        Integer maxOvers,
        String status,
        String result,
        long lastSeq
) {
}
