package org.example.krikbuzzlive.prediction;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{matchId}")
@RequiredArgsConstructor
public class PredictionController {

    private final PredictionService service;

    /** Predict the runs bucket of an over that has not started. 201, or 409 if locked / already predicted. */
    @PostMapping("/predictions")
    public ResponseEntity<PredictionResponse> predict(@PathVariable("matchId") String matchId,
                                                      @AuthenticationPrincipal Long userId,
                                                      @Valid @RequestBody PredictionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.submit(matchId, userId, req));
    }

    /** Which over is up for prediction right now, and what did I pick? */
    @GetMapping("/predictions/next")
    public NextOverResponse next(@PathVariable("matchId") String matchId, @AuthenticationPrincipal Long userId) {
        return service.next(matchId, userId);
    }

    @GetMapping("/predictions/mine")
    public Map<String, List<PredictionResponse>> mine(@PathVariable("matchId") String matchId,
                                                      @AuthenticationPrincipal Long userId) {
        return Map.of("predictions", service.mine(matchId, userId));
    }

    @GetMapping("/leaderboard")
    public LeaderboardResponse leaderboard(@PathVariable("matchId") String matchId,
                                           @RequestParam(name = "limit", defaultValue = "50") int limit) {
        return new LeaderboardResponse(service.leaderboard(matchId, limit));
    }
//    @GetMapping("/predictions/score")
//    public int getmypoints(@PathVariable("matchId") String matchId,@AuthenticationPrincipal Long userId){
//        return service.getmypoints();
//    }
}
