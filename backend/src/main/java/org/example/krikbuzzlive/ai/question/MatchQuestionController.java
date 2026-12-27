package org.example.krikbuzzlive.ai.question;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{matchId}/ask")
@RequiredArgsConstructor
public class MatchQuestionController {

    private final MatchQuestionService questionService;

    @PostMapping
    public ResponseEntity<MatchQuestionResponse> ask(
            @PathVariable String matchId,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody MatchQuestionRequest request
    ) {

        if (userId == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        MatchQuestionResponse response =
                questionService.ask(matchId, request.question().trim());

        return ResponseEntity.ok(response);
    }
}