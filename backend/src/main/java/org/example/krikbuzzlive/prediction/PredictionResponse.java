
package org.example.krikbuzzlive.prediction;

import java.time.Instant;

public record PredictionResponse(
        Long id,
        String matchId,
        int cycleNumber,
        int innings,
        int over,
        String bucket,
        String status,
        int points,
        Instant createdAt
) {

    public static PredictionResponse from(Prediction p) {
        return new PredictionResponse(
                p.getId(),
                p.getMatchId(),
                p.getCycleNumber(),
                p.getInningsNumber(),
                p.getOverNumber(),
                p.getBucket(),
                p.getStatus().name(),
                p.getPoints(),
                p.getCreatedAt()
        );
    }
}
