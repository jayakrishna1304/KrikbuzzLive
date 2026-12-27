
package org.example.krikbuzzlive.realtime;

public record BallCommentaryMessage(
        String type,
        String matchId,
        long seq,
        String text
) {}
