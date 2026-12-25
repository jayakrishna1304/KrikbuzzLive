
package org.example.krikbuzzlive.prediction;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{matchId}/predictions")
@RequiredArgsConstructor
public class PredictionController {

    private final PredictionService service;

    @PostMapping
    public PredictionResponse submit(
            @PathVariable String matchId,
            @RequestAttribute("userId") Long userId,
            @RequestBody PredictionRequest req
    ) {
        return service.submit(matchId, userId, req);
    }

    @GetMapping("/next")
    public NextOverResponse next(
            @PathVariable String matchId,
            @RequestAttribute("userId") Long userId
    ) {
        return service.next(matchId, userId);
    }

    @GetMapping("/mine")
    public List<PredictionResponse> mine(
            @PathVariable String matchId,
            @RequestAttribute("userId") Long userId
    ) {
        return service.mine(matchId, userId);
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardEntry> leaderboard(
            @PathVariable String matchId,
            @RequestParam(defaultValue = "30") int limit
    ) {
        return service.leaderboard(matchId, limit);
    }
}
