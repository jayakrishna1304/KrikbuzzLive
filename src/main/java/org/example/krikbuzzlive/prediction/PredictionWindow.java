
package org.example.krikbuzzlive.prediction;

import java.util.List;

/**
 * Which overs may still be predicted?
 * Pure rules, decided on the server from the balls table,
 * never from the client's clock.
 */
public final class PredictionWindow {

    private PredictionWindow() {}

    public static final List<String> BUCKETS =
            List.of("0-5", "6-10", "11+");

    public enum Verdict {
        OPEN, LOCKED, TOO_FAR_AHEAD, INVALID
    }

    /**
     * @param latestCycle latest cycle number, 0 if no innings exists
     * @param latestInnings innings number within that cycle
     * @param latestLive whether that innings is still being played
     * @param nextOver first over that has NOT started
     * @param maxOvers overs in an innings
     */
    public record Snapshot(
            int latestCycle,
            int latestInnings,
            boolean latestLive,
            int nextOver,
            int maxOvers
    ) {}

    public record Target(int cycle, int innings, int over) {}

    public static Verdict check(
            int cycle,
            int innings,
            int over,
            Snapshot s
    ) {

        if (cycle < 1 || innings < 1 || innings > 2
                || over < 0 || over >= s.maxOvers()) {
            return Verdict.INVALID;
        }

        if (s.latestCycle() == 0) {
            return cycle == 1 && innings == 1
                    ? Verdict.OPEN : Verdict.TOO_FAR_AHEAD;
        }

        if (cycle > s.latestCycle() + 1) {
            return Verdict.TOO_FAR_AHEAD;
        }

        if (cycle == s.latestCycle() + 1) {
            return cycle == s.latestCycle() + 1
                    && innings == 1
                    ? Verdict.OPEN : Verdict.TOO_FAR_AHEAD;
        }

        if (cycle < s.latestCycle()) {
            return Verdict.LOCKED;
        }

        if (innings > s.latestInnings() + 1) {
            return Verdict.TOO_FAR_AHEAD;
        }

        if (innings < s.latestInnings()) {
            return Verdict.LOCKED;
        }

        if (innings == s.latestInnings() + 1) {
            return Verdict.OPEN;
        }

        if (!s.latestLive()) {
            return Verdict.LOCKED;
        }

        return over >= s.nextOver()
                ? Verdict.OPEN
                : Verdict.LOCKED;
    }

    /**
     * The over a fan should be predicting right now.
     */
    public static Target next(Snapshot s) {

        if (s.latestCycle() == 0) {
            return new Target(1, 1, 0);
        }

        if (s.latestInnings() == 1) {

            if (!s.latestLive() || s.nextOver() >= s.maxOvers()) {
                return new Target(s.latestCycle(), 2, 0);
            }

            return new Target(
                    s.latestCycle(),
                    1,
                    s.nextOver()
            );
        }

        if (!s.latestLive() || s.nextOver() >= s.maxOvers()) {
            return new Target(
                    s.latestCycle() + 1,
                    1,
                    0
            );
        }

        return new Target(
                s.latestCycle(),
                2,
                s.nextOver()
        );
    }
}
