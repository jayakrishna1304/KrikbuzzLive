package org.example.krikbuzzlive.match.engine;

import org.example.krikbuzzlive.match.ExtraType;

/** One delivery, before it is saved. Pure data, no Spring, no database. */
public record Delivery(
        int overNumber,        // 0-based
        int ballNumber,        // 1..6 : the legal-ball slot this delivery belongs to
        long strikerId,
        long nonStrikerId,
        long bowlerId,
        int batsmanRuns,
        int extras,
        ExtraType extraType,
        boolean legal,         // false for wides and no-balls
        boolean wicket,
        String wicketType,
        Long playerOutId) {

    public int totalRuns() {
        return batsmanRuns + extras;
    }
}
