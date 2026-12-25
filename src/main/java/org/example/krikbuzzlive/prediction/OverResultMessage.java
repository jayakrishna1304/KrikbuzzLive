package org.example.krikbuzzlive.prediction;

/** WebSocket push: {"type":"over_result", ...} when an over ends and predictions are scored. */
public record OverResultMessage(
        String type,
        String matchId,
        int cycleNumber,
        int innings,
        int over,
        int runs,
        String bucket
) {}