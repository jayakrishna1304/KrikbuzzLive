package org.example.krikbuzzlive.chat;

import jakarta.validation.Valid;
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
public class ChatController {

    private final ChatService service;

    /**
     * POST /api/matches/{matchId}/chat?cycleNumber=1
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatMessageDto> post(
            @PathVariable("matchId") String matchId,
            @RequestParam("cycleNumber") int cycleNumber,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ChatRequest req
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.post(
                        matchId,
                        cycleNumber,
                        userId,
                        req.text()
                ));
    }

    /**
     * GET /api/matches/{matchId}/chat
     * ?cycleNumber=1&limit=50&afterId=100
     */
    @GetMapping("/chat")
    public ChatHistoryResponse history(
            @PathVariable("matchId") String matchId,
            @RequestParam("cycleNumber") int cycleNumber,
            @RequestParam(name = "limit", defaultValue = "50") int limit,
            @RequestParam(name = "afterId", required = false) Long afterId
    ) {
        return new ChatHistoryResponse(
                service.history(matchId, cycleNumber, limit, afterId)
        );
    }
}