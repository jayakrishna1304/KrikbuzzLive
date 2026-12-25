
package org.example.krikbuzzlive.prediction;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PredictionWindowTest {

    @Test
    void buckets_shouldContainAllSupportedBuckets() {
        assertEquals(
                java.util.List.of("0-5", "6-10", "11+"),
                PredictionWindow.BUCKETS
        );
    }

    @Test
    void check_shouldOpenFirstInningsWhenNoInningsExists() {
        var snapshot = new PredictionWindow.Snapshot(
                0, 0, false, 0, 20
        );

        assertEquals(
                PredictionWindow.Verdict.OPEN,
                PredictionWindow.check(1, 1, 0, snapshot)
        );
    }

    @Test
    void check_shouldRejectFutureInningsWhenNoInningsExists() {
        var snapshot = new PredictionWindow.Snapshot(
                0, 0, false, 0, 20
        );

        assertEquals(
                PredictionWindow.Verdict.TOO_FAR_AHEAD,
                PredictionWindow.check(1, 2, 0, snapshot)
        );
    }

    @Test
    void check_shouldOpenCurrentOver() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.OPEN,
                PredictionWindow.check(1, 1, 5, snapshot)
        );
    }

    @Test
    void check_shouldOpenFutureOver() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.OPEN,
                PredictionWindow.check(1, 1, 8, snapshot)
        );
    }

    @Test
    void check_shouldLockAlreadyStartedOver() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.LOCKED,
                PredictionWindow.check(1, 1, 4, snapshot)
        );
    }

    @Test
    void check_shouldOpenSecondInningsWhenFirstInningsIsCurrent() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.OPEN,
                PredictionWindow.check(1, 2, 0, snapshot)
        );
    }

    @Test
    void check_shouldLockPreviousInnings() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 2, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.LOCKED,
                PredictionWindow.check(1, 1, 0, snapshot)
        );
    }

    @Test
    void check_shouldLockPreviousCycle() {
        var snapshot = new PredictionWindow.Snapshot(
                2, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.LOCKED,
                PredictionWindow.check(1, 1, 0, snapshot)
        );
    }

    @Test
    void check_shouldOpenNextCycleFirstInnings() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 2, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.OPEN,
                PredictionWindow.check(2, 1, 0, snapshot)
        );
    }

    @Test
    void check_shouldRejectNextCycleSecondInnings() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 2, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.TOO_FAR_AHEAD,
                PredictionWindow.check(2, 2, 0, snapshot)
        );
    }

    @Test
    void check_shouldRejectCycleTooFarAhead() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.TOO_FAR_AHEAD,
                PredictionWindow.check(3, 1, 0, snapshot)
        );
    }

    @Test
    void check_shouldRejectInvalidCycle() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.INVALID,
                PredictionWindow.check(0, 1, 0, snapshot)
        );
    }

    @Test
    void check_shouldRejectInvalidInnings() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.INVALID,
                PredictionWindow.check(1, 0, 0, snapshot)
        );

        assertEquals(
                PredictionWindow.Verdict.INVALID,
                PredictionWindow.check(1, 3, 0, snapshot)
        );
    }

    @Test
    void check_shouldRejectNegativeOver() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.INVALID,
                PredictionWindow.check(1, 1, -1, snapshot)
        );
    }

    @Test
    void check_shouldRejectOverEqualToMaxOvers() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.INVALID,
                PredictionWindow.check(1, 1, 20, snapshot)
        );
    }

    @Test
    void check_shouldLockOverWhenInningsIsNotLive() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, false, 5, 20
        );

        assertEquals(
                PredictionWindow.Verdict.LOCKED,
                PredictionWindow.check(1, 1, 5, snapshot)
        );
    }

    @Test
    void next_shouldReturnFirstInningsWhenNoInningsExists() {
        var snapshot = new PredictionWindow.Snapshot(
                0, 0, false, 0, 20
        );

        assertEquals(
                new PredictionWindow.Target(1, 1, 0),
                PredictionWindow.next(snapshot)
        );
    }

    @Test
    void next_shouldReturnCurrentOverForLiveFirstInnings() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 5, 20
        );

        assertEquals(
                new PredictionWindow.Target(1, 1, 5),
                PredictionWindow.next(snapshot)
        );
    }

    @Test
    void next_shouldReturnSecondInningsWhenFirstIsCompleted() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, false, 10, 20
        );

        assertEquals(
                new PredictionWindow.Target(1, 2, 0),
                PredictionWindow.next(snapshot)
        );
    }

    @Test
    void next_shouldReturnSecondInningsWhenFirstReachesMaxOvers() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 1, true, 20, 20
        );

        assertEquals(
                new PredictionWindow.Target(1, 2, 0),
                PredictionWindow.next(snapshot)
        );
    }

    @Test
    void next_shouldReturnCurrentOverForLiveSecondInnings() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 2, true, 8, 20
        );

        assertEquals(
                new PredictionWindow.Target(1, 2, 8),
                PredictionWindow.next(snapshot)
        );
    }

    @Test
    void next_shouldReturnNextCycleWhenSecondInningsIsCompleted() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 2, false, 10, 20
        );

        assertEquals(
                new PredictionWindow.Target(2, 1, 0),
                PredictionWindow.next(snapshot)
        );
    }

    @Test
    void next_shouldReturnNextCycleWhenSecondInningsReachesMaxOvers() {
        var snapshot = new PredictionWindow.Snapshot(
                1, 2, true, 20, 20
        );

        assertEquals(
                new PredictionWindow.Target(2, 1, 0),
                PredictionWindow.next(snapshot)
        );
    }
}
