package org.example.krikbuzzlive.match;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchRepository matchRepo;
    private final BallQueryService ballQuery;
    private final ScoreboardService scoreboardService;
    private final MatchSimulator simulator;

    /** LIVE first, then UPCOMING, then COMPLETED. */
    @GetMapping
    public List<MatchResponse> list() {
        return matchRepo.findAll().stream()
                .sorted(Comparator.comparingInt((Match m) -> m.getStatus().ordinal() == 1 ? 0 : m.getStatus() == MatchStatus.UPCOMING ? 1 : 2)
                        .thenComparing(Match::getId))
                .map(MatchResponse::from)
                .toList();
    }
//    @GetMapping("/{matchId}/viewers")
//    public int getviewerspermatch(@PathVariable String matchId){
//        return ballQuery.getviewerspermatch(matchId);
//    }

    /** Every ball after seq, oldest first. Optional ?limit= for a lighter first load. */
    @GetMapping("/{id}/balls")
    public BallsResponse balls(@PathVariable("id") String id,
                               @RequestParam(name = "since", defaultValue = "0") long since,
                               @RequestParam(name = "limit", required = false) Integer limit) {
        return new BallsResponse(ballQuery.since(id, since, limit));
    }

    @GetMapping("/{id}/scoreboard")
    public Scoreboard scoreboard(@PathVariable("id") String id) {
        return scoreboardService.current(id);
    }

    /** Admin only. Bowls N balls right now (default 1, max 60). */
    @PostMapping("/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> simulate(@PathVariable("id") String id,
                                        @RequestBody(required = false) SimulateRequest req) {
        if (!matchRepo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }
        int n = (req == null || req.balls() == null) ? 1 : Math.min(Math.max(req.balls(), 1), 60);
        long lastSeq = 0;
        for (int i = 0; i < n; i++) {
            lastSeq = simulator.advance(id).seq();
        }
        return Map.of("generated", n, "lastSeq", lastSeq);
    }
}
