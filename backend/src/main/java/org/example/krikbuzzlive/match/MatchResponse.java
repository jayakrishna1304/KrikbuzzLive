package org.example.krikbuzzlive.match;

import java.time.Instant;

public record MatchResponse(String id, String teamOne, String teamTwo, MatchFormat format,
                            MatchStatus status, String venue, Instant startTime) {
    public static MatchResponse from(Match m) {
        return new MatchResponse(m.getId(), m.getTeamOne(), m.getTeamTwo(), m.getFormat(),
                m.getStatus(), m.getVenue(), m.getStartTime());
    }
}
