package org.example.krikbuzzlive.prediction;

import java.util.List;

/** Which overs may still be predicted? Pure rules, decided on the server from the balls table, never from the client's clock. */
public final class PredictionWindow {

    private PredictionWindow() {}

    public static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    public enum Verdict { OPEN, LOCKED, TOO_FAR_AHEAD, INVALID }

    /**
     * @param latestInnings number of the newest innings, 0 if nothing has been bowled yet
     * @param latestLive    is that innings still being played
     * @param nextOver      first over of that innings that has NOT started (last ball's over + 1)
     * @param maxOvers      overs in an innings (20 for T20)
     */
    public record Snapshot(int latestInnings, boolean latestLive, int nextOver, int maxOvers) {}

    public record Target(int innings, int over) {}

    public static Verdict check(int innings, int over, Snapshot s) {
        if (innings < 1 || over < 0 || over >= s.maxOvers()) return Verdict.INVALID;
        if (innings > s.latestInnings() + 1) return Verdict.TOO_FAR_AHEAD;
        if (innings == s.latestInnings() + 1) return Verdict.OPEN;       // that innings has not begun
        if (innings < s.latestInnings()) return Verdict.LOCKED;          // an old innings
        if (!s.latestLive()) return Verdict.LOCKED;                      // this innings already finished
        return over >= s.nextOver() ? Verdict.OPEN : Verdict.LOCKED;     // the over has (or has not) started
    }

    /** The over a fan should be predicting right now. */
    public static Target next(Snapshot s) {
        if (s.latestInnings() == 0) return new Target(1, 0);
        if (!s.latestLive() || s.nextOver() >= s.maxOvers()) return new Target(s.latestInnings() + 1, 0);
        return new Target(s.latestInnings(), s.nextOver());
    }
}
