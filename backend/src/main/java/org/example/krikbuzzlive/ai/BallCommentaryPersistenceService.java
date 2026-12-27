
package org.example.krikbuzzlive.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.example.krikbuzzlive.match.BallDto;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class BallCommentaryPersistenceService {

    private static final String PROVIDER = "GEMINI";
    private static final String MODEL = "gemini-3.5-flash-lite";

    private final BallCommentaryRepository repository;

    /**
     * Creates one MongoDB document per match and ball sequence.
     *
     * Document ID format:
     * matchId_seq
     *
     * Example:
     * demo_125
     */
    public BallCommentary createPending(BallDto ball) {

        String id = ball.matchId() + "_" + ball.seq();

        var existing = repository.findById(id);

        if (existing.isPresent()) {
            return existing.get();
        }

        Instant now = Instant.now();

        BallCommentary document = BallCommentary.builder()
                .id(id)
                .matchId(ball.matchId())
                .ballSeq(ball.seq())
                .cycleNumber(ball.cycleNumber())
                .innings(ball.innings())
                .over(ball.over())
                .ball(ball.ball())
                .strikerId(ball.strikerId())
                .striker(ball.striker())
                .bowlerId(ball.bowlerId())
                .bowler(ball.bowler())
                .batsmanRuns(ball.batsmanRuns())
                .extras(ball.extras())
                .totalRuns(ball.totalRuns())
                .extraType(ball.extraType())
                .legal(ball.legal())
                .wicket(ball.wicket())
                .wicketType(ball.wicketType())
                .playerOutId(ball.playerOutId())
                .provider(PROVIDER)
                .model(MODEL)
                .status("PENDING")
                .attempts(0)
                .createdAt(now)
                .updatedAt(now)
                .build();

        try {
            return repository.save(document);

        } catch (DuplicateKeyException exception) {

            // Another concurrent request created this ball document.
            return repository.findById(id)
                    .orElseThrow(() -> exception);
        }
    }

    /**
     * Marks commentary generation as successful.
     */
    public void markCompleted(
            BallCommentary document,
            String text
    ) {

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Commentary cannot be empty"
            );
        }

        document.setCommentary(text.trim());
        document.setStatus("COMPLETED");
        document.setProvider(PROVIDER);
        document.setModel(MODEL);
        document.setAttempts(document.getAttempts() + 1);
        document.setErrorMessage(null);
        document.setUpdatedAt(Instant.now());

        repository.save(document);
    }

    /**
     * Marks commentary generation as failed.
     */
    public void markFailed(
            BallCommentary document,
            Exception exception
    ) {

        document.setStatus("FAILED");
        document.setProvider(PROVIDER);
        document.setModel(MODEL);
        document.setAttempts(document.getAttempts() + 1);

        String error = exception.getMessage();

        document.setErrorMessage(
                error == null || error.isBlank()
                        ? "Unknown Gemini generation error"
                        : error
        );

        document.setUpdatedAt(Instant.now());

        repository.save(document);

        log.warn(
                "Commentary marked FAILED: match={}, seq={}, attempts={}",
                document.getMatchId(),
                document.getBallSeq(),
                document.getAttempts()
        );
    }
}
