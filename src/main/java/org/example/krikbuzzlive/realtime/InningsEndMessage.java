package org.example.krikbuzzlive.realtime;

import org.example.krikbuzzlive.match.EndReason;

/** {"type":"innings_end", ...}  pushed when an innings finishes. */
public record InningsEndMessage(String type, String matchId, int innings, int runs, int wickets, EndReason reason) {}
