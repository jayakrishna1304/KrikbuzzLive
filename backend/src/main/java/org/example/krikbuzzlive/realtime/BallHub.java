
package org.example.krikbuzzlive.realtime;

import jakarta.annotation.PreDestroy;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import lombok.extern.slf4j.Slf4j;

import org.example.krikbuzzlive.ai.AiCommentaryPreferenceService;
import org.example.krikbuzzlive.auth.Role;
import org.example.krikbuzzlive.auth.User;
import org.example.krikbuzzlive.auth.UserRepository;
import org.example.krikbuzzlive.match.BallDto;
import org.example.krikbuzzlive.match.BallQueryService;
import org.example.krikbuzzlive.match.MatchRepository;
import org.example.krikbuzzlive.match.MatchSequence;
import org.example.krikbuzzlive.match.MatchSequenceRepository;
import org.example.krikbuzzlive.realtime.ClientChannel.Outbound;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class BallHub extends TextWebSocketHandler {

    private static final int REPLAY_PAGE = 500;
    private static final int SEND_TIME_LIMIT_MS = 5000;
    private static final int BUFFER_LIMIT_BYTES = 512 * 1024;

    private final BallQueryService ballQuery;
    private final MatchRepository matches;
    private final MatchSequenceRepository sequences;
    private final ObjectMapper mapper;
    private final AiCommentaryPreferenceService preferenceService;
    private final UserRepository userRepository;

    private final Map<String, Set<Client>> byMatch =
            new ConcurrentHashMap<>();

    private final Map<String, Client> bySession =
            new ConcurrentHashMap<>();

    private final ExecutorService senders =
            Executors.newFixedThreadPool(
                    Math.max(4, Runtime.getRuntime().availableProcessors()),
                    r -> {
                        Thread t = new Thread(r, "ws-send");
                        t.setDaemon(true);
                        return t;
                    }
            );

    public BallHub(
            BallQueryService ballQuery,
            MatchRepository matches,
            MatchSequenceRepository sequences,
            ObjectMapper mapper,
            AiCommentaryPreferenceService preferenceService,
            UserRepository userRepository
    ) {
        this.ballQuery = ballQuery;
        this.matches = matches;
        this.sequences = sequences;
        this.mapper = mapper;
        this.preferenceService = preferenceService;
        this.userRepository = userRepository;
    }

    // ---------------------------------------------------------
    // Fan connects
    // ---------------------------------------------------------

    @Override
    public void afterConnectionEstablished(WebSocketSession raw)
            throws Exception {

        var params = UriComponentsBuilder
                .fromUri(raw.getUri())
                .build()
                .getQueryParams();

        String matchId = params.getFirst("matchId");

        if (matchId == null || !matches.existsById(matchId)) {
            raw.close(
                    CloseStatus.POLICY_VIOLATION
                            .withReason("Unknown matchId")
            );
            return;
        }

        Principal principal = raw.getPrincipal();

        if (principal == null) {
            raw.close(
                    CloseStatus.NOT_ACCEPTABLE
                            .withReason("Authentication required")
            );
            return;
        }

        Long userId;

        try {
            userId = Long.parseLong(principal.getName());
        } catch (NumberFormatException ex) {
            raw.close(
                    CloseStatus.NOT_ACCEPTABLE
                            .withReason("Invalid authenticated user")
            );
            return;
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null || !user.isEnabled()) {
            raw.close(
                    CloseStatus.NOT_ACCEPTABLE
                            .withReason("Invalid user")
            );
            return;
        }

        Role role = user.getRole();

        boolean commentaryEnabled =
                role == Role.FAN &&
                        preferenceService.isEnabled(userId);

        WebSocketSession session =
                new ConcurrentWebSocketSessionDecorator(
                        raw,
                        SEND_TIME_LIMIT_MS,
                        BUFFER_LIMIT_BYTES
                );

        Client client = new Client(
                matchId,
                session,
                startingSeq(matchId, params.getFirst("since")),
                userId,
                role,
                commentaryEnabled
        );

        bySession.put(raw.getId(), client);

        byMatch.computeIfAbsent(
                matchId,
                k -> ConcurrentHashMap.newKeySet()
        ).add(client);

        catchUp(client);
    }

    private long startingSeq(String matchId, String sinceParam) {

        if (sinceParam != null) {
            try {
                return Math.max(
                        0,
                        Long.parseLong(sinceParam.trim())
                );
            } catch (NumberFormatException ignored) {
                log.debug("Invalid WebSocket since parameter.");
            }
        }

        return sequences.findById(matchId)
                .map(MatchSequence::getLastSeq)
                .orElse(0L);
    }

    // ---------------------------------------------------------
    // Replay missed balls before live updates
    // ---------------------------------------------------------

    private void catchUp(Client client) {

        try {
            long cursor = client.channel.lastSeq();

            while (true) {

                List<BallDto> page =
                        ballQuery.since(
                                client.matchId,
                                cursor,
                                REPLAY_PAGE
                        );

                for (BallDto ball : page) {

                    client.channel.replay(
                            new Outbound(
                                    ball.seq(),
                                    writeBall(ball)
                            )
                    );
                }

                if (page.size() < REPLAY_PAGE) {
                    break;
                }

                cursor = page.get(page.size() - 1).seq();
            }

            client.channel.finishReplay();

        } catch (Exception e) {

            log.warn(
                    "Replay failed for match {}: {}",
                    client.matchId,
                    e.toString()
            );

            client.close(CloseStatus.SERVER_ERROR);
        }
    }

    // ---------------------------------------------------------
    // Ball broadcasting: every connected user
    // ---------------------------------------------------------

    public void broadcastBall(BallDto ball) {

        publish(
                ball.matchId(),
                new Outbound(
                        ball.seq(),
                        writeBall(ball)
                )
        );
    }

    /*
     * IMPORTANT:
     * Frontend expects:
     *
     * {
     *   "type": "ball",
     *   "ball": { ...BallDto fields... }
     * }
     */

    private String writeBall(BallDto ball) {

        try {
            return mapper.writeValueAsString(
                    Map.of(
                            "type", "ball",
                            "ball", ball
                    )
            );
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Unable to serialize ball WebSocket message",
                    e
            );
        }
    }

    // ---------------------------------------------------------
    // AI commentary: opted-in FAN users only
    // ---------------------------------------------------------

    public void broadcastCommentary(
            String matchId,
            Object message
    ) {

        Set<Client> fans = byMatch.get(matchId);

        if (fans == null) {
            return;
        }

        Outbound outbound = new Outbound(
                null,
                write(message)
        );

        for (Client client : fans) {

            if (client.role == Role.FAN
                    && client.aiCommentaryEnabled) {

                client.channel.live(outbound);
            }
        }
    }

    // ---------------------------------------------------------
    // Other messages: everyone connected to the match
    // ---------------------------------------------------------

    public void broadcast(String matchId, Object message) {

        publish(
                matchId,
                new Outbound(
                        null,
                        write(message)
                )
        );
    }

    private void publish(String matchId, Outbound outbound) {

        Set<Client> clients = byMatch.get(matchId);

        if (clients == null) {
            return;
        }

        for (Client client : clients) {
            client.channel.live(outbound);
        }
    }

    // ---------------------------------------------------------
    // Update commentary preference without reconnecting
    // ---------------------------------------------------------

    public void updateCommentaryPreference(
            Long userId,
            boolean enabled
    ) {

        for (Client client : bySession.values()) {

            if (userId.equals(client.userId)
                    && client.role == Role.FAN) {

                client.aiCommentaryEnabled = enabled;
            }
        }
    }

    // ---------------------------------------------------------
    // Connected viewers
    // ---------------------------------------------------------

    public int connectedFans(String matchId) {

        Set<Client> clients = byMatch.get(matchId);

        return clients == null ? 0 : clients.size();
    }

    public int getViewersPerMatch(String matchId) {
        return connectedFans(matchId);
    }

    private String write(Object object) {

        try {
            return mapper.writeValueAsString(object);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Unable to serialize WebSocket message",
                    e
            );
        }
    }

    // ---------------------------------------------------------
    // Fan leaves
    // ---------------------------------------------------------

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status
    ) {
        remove(session.getId());
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception
    ) {
        remove(session.getId());
    }

    private void remove(String sessionId) {

        Client client = bySession.remove(sessionId);

        if (client == null) {
            return;
        }

        client.closed = true;

        Set<Client> clients = byMatch.get(client.matchId);

        if (clients != null) {
            clients.remove(client);

            if (clients.isEmpty()) {
                byMatch.remove(client.matchId, clients);
            }
        }
    }

    @PreDestroy
    void shutdown() {
        senders.shutdownNow();
    }

    // ---------------------------------------------------------
    // One connected fan
    // ---------------------------------------------------------

    private final class Client {

        final String matchId;
        final WebSocketSession session;
        final ClientChannel channel;

        final Long userId;
        final Role role;

        final Queue<String> outbox =
                new ConcurrentLinkedQueue<>();

        final AtomicBoolean draining =
                new AtomicBoolean(false);

        volatile boolean aiCommentaryEnabled;
        volatile boolean closed;

        Client(
                String matchId,
                WebSocketSession session,
                long since,
                Long userId,
                Role role,
                boolean commentaryEnabled
        ) {

            this.matchId = matchId;
            this.session = session;
            this.userId = userId;
            this.role = role;
            this.aiCommentaryEnabled = commentaryEnabled;

            this.channel = new ClientChannel(
                    since,
                    this::enqueue
            );
        }

        void enqueue(String json) {

            if (closed) {
                return;
            }

            outbox.add(json);
            schedule();
        }

        void schedule() {

            if (draining.compareAndSet(false, true)) {

                try {
                    senders.execute(this::drain);

                } catch (RuntimeException e) {

                    draining.set(false);

                    log.warn(
                            "Unable to schedule WebSocket message: {}",
                            e.toString()
                    );

                    close(CloseStatus.SERVICE_RESTARTED);
                }
            }
        }

        void drain() {

            try {

                String message;

                while (!closed
                        && (message = outbox.poll()) != null) {

                    session.sendMessage(
                            new TextMessage(message)
                    );
                }

            } catch (Exception e) {

                close(CloseStatus.SESSION_NOT_RELIABLE);

            } finally {

                draining.set(false);

                if (!closed && !outbox.isEmpty()) {
                    schedule();
                }
            }
        }

        void close(CloseStatus status) {

            closed = true;

            try {
                session.close(status);
            } catch (Exception ignored) {
                // Session may already be closed.
            }

            remove(session.getId());
        }
    }
}
