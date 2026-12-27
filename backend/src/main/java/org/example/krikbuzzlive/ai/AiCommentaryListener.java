
package org.example.krikbuzzlive.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.example.krikbuzzlive.match.BallRecordedEvent;
import org.example.krikbuzzlive.realtime.BallCommentaryMessage;
import org.example.krikbuzzlive.realtime.BallHub;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiCommentaryListener {

    private final AiCommentaryService commentaryService;
    private final BallCommentaryPersistenceService persistenceService;
    private final BallHub ballHub;

    /**
     * Every committed ball triggers AI commentary generation.
     *
     * Runs asynchronously so Gemini never blocks live ball broadcasting.
     */
    @Async("aiCommentaryExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onBallRecorded(BallRecordedEvent event) {

        var ball = event.ball();

        BallCommentary document = null;

        try {

            // 1. Create or retrieve the MongoDB document.
            document = persistenceService.createPending(ball);

            // 2. Avoid duplicate Gemini API calls for completed records.
            if ("COMPLETED".equals(document.getStatus())) {
                return;
            }

            // 3. Generate commentary using Gemini.
            String commentary =
                    commentaryService.generateCommentary(ball);

            // 4. Persist generated commentary in MongoDB.
            persistenceService.markCompleted(
                    document,
                    commentary
            );

            // 5. Prepare the WebSocket message.
            BallCommentaryMessage message =
                    new BallCommentaryMessage(
                            "commentary",
                            ball.matchId(),
                            ball.seq(),
                            commentary
                    );

            // 6. Deliver to fans who enabled commentary.
            ballHub.broadcastCommentary(
                    ball.matchId(),
                    message
            );

            log.info(
                    "Gemini commentary completed: match={}, seq={}",
                    ball.matchId(),
                    ball.seq()
            );

        } catch (Exception ex) {

            log.error(
                    "Gemini commentary failed: match={}, seq={}",
                    ball.matchId(),
                    ball.seq(),
                    ex
            );

            if (document != null) {

                try {
                    persistenceService.markFailed(document, ex);

                } catch (Exception persistenceError) {

                    log.error(
                            "Failed to persist AI failure status",
                            persistenceError
                    );
                }
            }
        }
    }
}
