
package org.example.krikbuzzlive.chat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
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

    static final int MAX_MESSAGES = 5;
    static final Duration WINDOW = Duration.ofSeconds(10);

    private final ChatMessageRepository repo;
    private final UserRepository users;
    private final MatchRepository matches;
    private final RateLimiter rateLimiter;
    private final ContentModerator moderator;
    private final BallHub hub;

    /**
     * Order matters:
     * match exists -> valid cycle -> valid text -> rate limit
     * -> moderation -> save -> push.
     */
    public ChatMessageDto post(
            String matchId,
            int cycleNumber,
            Long userId,
            String rawText
    ) {
        if (!matches.existsById(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Match not found"
            );
        }

        if (cycleNumber < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid cycle number"
            );
        }

        String text = rawText == null ? "" : rawText.trim();

        if (text.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Message is empty"
            );
        }

        if (text.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message is too long (max 500)"
            );
        }

        if (!rateLimiter.tryAcquire(
                "chat:" + userId, MAX_MESSAGES, WINDOW
        )) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Slow down: max 5 messages per 10 seconds"
            );
        }

        User user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Unknown user"
                ));

        ModerationResult verdict = moderator.check(text);

        ChatMessage m = new ChatMessage();
        m.setUserId(userId);
        m.setMatchId(matchId);
        m.setCycleNumber(cycleNumber);
        m.setMessage(text);

        if (verdict.blocked()) {
            m.setModerationStatus(ModerationStatus.BLOCKED);
            m.setModerationReason(verdict.reason());

            repo.save(m);

            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Message blocked: " + verdict.reason()
            );
        }

        m.setModerationStatus(ModerationStatus.APPROVED);

        ChatMessageDto dto =
                ChatMessageDto.of(repo.save(m), user.getName());

        // Broadcast only after the message has been saved.
        // DTO carries cycleNumber so clients can filter by cycle.
        hub.broadcast(matchId, dto);

        return dto;
    }

    /**
     * Oldest first.
     *
     * Without afterId: returns the latest limit messages
     * from the requested cycle.
     *
     * With afterId: returns approved messages newer than
     * afterId from the requested cycle.
     */
    public List<ChatMessageDto> history(
            String matchId,
            int cycleNumber,
            int limit,
            Long afterId
    ) {
        if (!matches.existsById(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Match not found"
            );
        }

        if (cycleNumber < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid cycle number"
            );
        }

        PageRequest page = PageRequest.of(
                0,
                Math.min(Math.max(limit, 1), 100)
        );

        List<ChatMessage> rows;

        if (afterId == null) {
            rows = new ArrayList<>(
                    repo.findByMatchIdAndCycleNumberAndModerationStatusOrderByIdDesc(
                            matchId,
                            cycleNumber,
                            ModerationStatus.APPROVED,
                            page
                    )
            );

            Collections.reverse(rows);

        } else {
            rows =
                    repo.findByMatchIdAndCycleNumberAndModerationStatusAndIdGreaterThanOrderByIdAsc(
                            matchId,
                            cycleNumber,
                            ModerationStatus.APPROVED,
                            afterId,
                            page
                    );
        }

        Map<Long, String> names = users.findAllById(
                        rows.stream()
                                .map(ChatMessage::getUserId)
                                .distinct()
                                .toList()
                )
                .stream()
                .collect(Collectors.toMap(
                        User::getId,
                        User::getName,
                        (a, b) -> a
                ));

        return rows.stream()
                .map(r -> ChatMessageDto.of(
                        r,
                        names.getOrDefault(r.getUserId(), "Fan")
                ))
                .toList();
    }
}
