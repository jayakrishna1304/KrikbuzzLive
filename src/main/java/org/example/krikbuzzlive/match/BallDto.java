package org.example.krikbuzzlive.match;

import java.time.Instant;

/**
 * One ball as the outside world sees it. The SAME shape is used for
 * GET /balls and for the WebSocket message, so the React code handles one format.
 */
public record BallDto(
        String type,            // always "ball"  (the WebSocket contract)
        String matchId,
        long seq,
        int innings,            // innings_number, keeps increasing for the looping demo
        int over,               // 0-based
        int ball,               // 1..6
        long strikerId,
        String striker,
        long bowlerId,
        String bowler,
        int batsmanRuns,
        int extras,
        int totalRuns,
        String extraType,
        boolean legal,
        boolean wicket,
        String wicketType,
        Long playerOutId,
        Instant createdAt) {

    public static BallDto from(Ball b, int inningsNumber) {
        return new BallDto("ball", b.getMatchId(), b.getSeq(), inningsNumber,
                b.getOverNumber(), b.getBallNumber(),
                b.getStrikerId(), b.getStrikerName(), b.getBowlerId(), b.getBowlerName(),
                b.getBatsmanRuns(), b.getExtras(), b.getTotalRuns(),
                b.getExtraType().name(), b.isLegalDelivery(), b.isWicket(),
                b.getWicketType(), b.getPlayerOutId(), b.getCreatedAt());
    }
}
