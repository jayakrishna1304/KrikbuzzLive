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

    /** 201 ok | 400 empty/too long | 422 abusive | 429 too many messages */
    @PostMapping("/chat")
    public ResponseEntity<ChatMessageDto> post(@PathVariable("matchId") String matchId,
                                               @AuthenticationPrincipal Long userId,
                                               @Valid @RequestBody ChatRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.post(matchId, userId, req.text()));
    }

    /** For the first screen load, and to catch up after a reconnect: ?afterId=<last id seen> */
    @GetMapping("/chat")
    public ChatHistoryResponse history(@PathVariable("matchId") String matchId,
                                       @RequestParam(name = "limit", defaultValue = "50") int limit,
                                       @RequestParam(name = "afterId", required = false) Long afterId) {
        return new ChatHistoryResponse(service.history(matchId, limit, afterId));
    }
}
