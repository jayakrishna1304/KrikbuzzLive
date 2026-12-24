package org.example.krikbuzzlive.match.engine;

/** The ONE place where overs and run rate are calculated. Unit-tested. */
public final class ScoreboardMath {

    private ScoreboardMath() {}

    /** Overs shown to fans. Legal balls only: 27 legal balls = "4.3". */
    public static String overs(int legalBalls) {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    /** runs per over, 2 decimals. 0 before the first legal ball. */
    public static double runRate(int runs, int legalBalls) {
        if (legalBalls <= 0) return 0.0;
        return Math.round(runs * 6.0 / legalBalls * 100.0) / 100.0;
    }

    /** Runs per over still needed in a chase, or null if there is no chase / nothing left to play. */
    public static Double requiredRate(Integer target, int runs, int legalBalls, int maxOvers) {
        if (target == null) return null;
        int ballsLeft = maxOvers * 6 - legalBalls;
        int needed = target - runs;
        if (ballsLeft <= 0 || needed <= 0) return null;
        return Math.round(needed * 6.0 / ballsLeft * 100.0) / 100.0;
    }

    /** Prediction buckets: 0-5, 6-10, 11+ */
    public static String bucketFor(int overRuns) {
        if (overRuns <= 5) return "0-5";
        if (overRuns <= 10) return "6-10";
        return "11+";
    }

    /** 10 points for the right bucket, 3 for the next one, otherwise 0. */
    public static int predictionPoints(String predicted, String actual) {
        java.util.List<String> order = java.util.List.of("0-5", "6-10", "11+");
        int diff = Math.abs(order.indexOf(predicted) - order.indexOf(actual));
        if (diff == 0) return 10;
        if (diff == 1) return 3;
        return 0;
    }
}
