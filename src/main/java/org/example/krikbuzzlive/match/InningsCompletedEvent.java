package org.example.krikbuzzlive.match;

public record InningsCompletedEvent(String matchId, int inningsNumber, int runs, int wickets, EndReason reason) {

}
