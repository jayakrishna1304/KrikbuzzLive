package org.example.krikbuzzlive.chat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.example.krikbuzzlive.auth.User;
import org.example.krikbuzzlive.auth.UserRepository;
import org.example.krikbuzzlive.common.RateLimiter;
import org.example.krikbuzzlive.match.MatchRepository;
import org.example.krikbuzzlive.realtime.BallHub;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ChatService {

    static final int MAX_MESSAGES = 5;                       // the contract: 5 messages ...
    static final Duration WINDOW = Duration.ofSeconds(10);   // ... per 10 seconds

    private final ChatMessageRepository repo;
    private final UserRepository users;
    private final MatchRepository matches;
    private final RateLimiter rateLimiter;
    private final ContentModerator moderator;
    private final BallHub hub;

    /**
     * Order matters: match exists -> valid text -> rate limit -> moderation -> save -> push.
     * Each repository call commits by itself, so fans only ever see messages that are really stored.
     */
    public ChatMessageDto post(String matchId, Long userId, String rawText) {
        if (!matches.existsById(matchId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }
        String text = rawText == null ? "" : rawText.trim();
        if (text.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message is empty");
        if (text.length() > 500) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message is too long (max 500)");

        if (!rateLimiter.tryAcquire("chat:" + userId, MAX_MESSAGES, WINDOW)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Slow down: max 5 messages per 10 seconds");
        }

        User user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));

        ModerationResult verdict = moderator.check(text);
        ChatMessage m = new ChatMessage();
        m.setUserId(userId);
        m.setMatchId(matchId);
        m.setMessage(text);
        if (verdict.blocked()) {
            m.setModerationStatus(ModerationStatus.BLOCKED);        // kept for audit, never shown to fans
            m.setModerationReason(verdict.reason());
            repo.save(m);
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Message blocked: " + verdict.reason());
        }
        m.setModerationStatus(ModerationStatus.APPROVED);
        ChatMessageDto dto = ChatMessageDto.of(repo.save(m), user.getName());
        hub.broadcast(matchId, dto);                                // realtime: every fan of this match
        return dto;
    }

    /** Oldest first. Without afterId: the latest `limit` messages. With afterId: everything newer than that id. */
    public List<ChatMessageDto> history(String matchId, int limit, Long afterId) {
        if (!matches.existsById(matchId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }
        PageRequest page = PageRequest.of(0, Math.min(Math.max(limit, 1), 100));
        List<ChatMessage> rows;
        if (afterId == null) {
            rows = new ArrayList<>(repo.findByMatchIdAndModerationStatusOrderByIdDesc(matchId, ModerationStatus.APPROVED, page));
            Collections.reverse(rows);
        } else {
            rows = repo.findByMatchIdAndModerationStatusAndIdGreaterThanOrderByIdAsc(matchId, ModerationStatus.APPROVED, afterId, page);
        }
        Map<Long, String> names = users.findAllById(rows.stream().map(ChatMessage::getUserId).distinct().toList()).stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));
        return rows.stream().map(r -> ChatMessageDto.of(r, names.getOrDefault(r.getUserId(), "Fan"))).toList();
    }
}
