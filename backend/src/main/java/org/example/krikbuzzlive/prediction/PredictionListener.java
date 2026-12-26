
package org.example.krikbuzzlive.prediction;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.example.krikbuzzlive.match.BallDto;
import org.example.krikbuzzlive.match.BallRecordedEvent;
import org.example.krikbuzzlive.realtime.BallHub;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Scores an over the moment its 6th legal ball is saved,
 * then pushes the result and the new leaderboard.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PredictionListener {

    private final PredictionService service;
    private final BallHub hub;

    @Order(10) // after the ball itself has been broadcast
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBall(BallRecordedEvent e) {

        if (!e.overCompleted()) {
            return;
        }

        BallDto b = e.ball();

        try {

            OverResult result = service.scoreOver(
                    b.matchId(),
                    b.cycleNumber(),
                    b.innings(),
                    b.over()
            );

            if (result == null) {
                return;
            }

            hub.broadcast(
                    b.matchId(),
                    new OverResultMessage(
                            "over_result",
                            b.matchId(),
                            result.getCycleNumber(),
                            result.getInningsNumber(),
                            result.getOverNumber(),
                            result.getActualRuns(),
                            result.getActualBucket()
                    )
            );

            hub.broadcast(
                    b.matchId(),
                    new LeaderboardMessage(
                            "leaderboard",
                            b.matchId(),
                            service.leaderboard(b.matchId(), 20)
                    )
            );

        } catch (Exception ex) {

            log.error(
                    "Scoring over {} of cycle {} innings {} failed",
                    b.over(),
                    b.cycleNumber(),
                    b.innings(),
                    ex
            ); // never break the live feed
        }
    }
}
