package org.example.krikbuzzlive.match;

public record Scoreboard(
        String matchId,
        String teamOne,
        String teamTwo,
        int inningsNumber,        // raw counter: 1, 2, 3, 4 ...
        int innings,              // what fans see: 1 or 2
        String battingTeam,
        String bowlingTeam,
        int runs,
        int wickets,
        int legalBalls,
        String overs,             // "4.3"  (legal balls only)
        double runRate,
        Integer target,
        Double requiredRate,
        Integer maxOvers,
        String status,            // NOT_STARTED / LIVE / COMPLETED
        String result,            // set once a chase has finished
        long lastSeq) {

}          // seq of the newest ball: the client's starting point
