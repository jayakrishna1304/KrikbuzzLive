package org.example.krikbuzzlive.chat;

import java.time.Instant;

/** One chat line. The same shape is returned by the API and pushed over the WebSocket ("type":"chat"). */
public record ChatMessageDto(String type, Long id, String matchId, Long userId, String name, String text, Instant createdAt) {
    public static ChatMessageDto of(ChatMessage m, String name) {
        return new ChatMessageDto("chat", m.getId(), m.getMatchId(), m.getUserId(), name, m.getMessage(), m.getCreatedAt());
    }
}
