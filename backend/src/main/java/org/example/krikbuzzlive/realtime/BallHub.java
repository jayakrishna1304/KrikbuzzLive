package org.example.krikbuzzlive.realtime;

import jakarta.annotation.PreDestroy;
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

/**
 * The WebSocket hub: /ws?matchId=demo&since=120
 *
 *  - since given   -> the fan gets every ball after that seq (from MySQL), then live balls
 *  - since missing -> live balls only
 *
 * Fan-out: a message is turned into JSON ONCE and put in every fan's outbox. A small thread pool
 * empties the outboxes, so one slow phone can never delay the others or the simulator.
 */
@Slf4j
@Component
public class BallHub extends TextWebSocketHandler {

    private static final int REPLAY_PAGE = 500;
    private static final int SEND_TIME_LIMIT_MS = 5_000;
    private static final int BUFFER_LIMIT_BYTES = 512 * 1024;

    private final BallQueryService ballQuery;
    private final MatchRepository matches;
    private final MatchSequenceRepository sequences;
    private final ObjectMapper mapper;

    private final Map<String, Set<Client>> byMatch = new ConcurrentHashMap<>();
    private final Map<String, Client> bySession = new ConcurrentHashMap<>();
    private final ExecutorService senders = Executors.newFixedThreadPool(
            Math.max(4, Runtime.getRuntime().availableProcessors()), r -> {
                Thread t = new Thread(r, "ws-send");
                t.setDaemon(true);
                return t;
            });

    public BallHub(BallQueryService ballQuery, MatchRepository matches,
                   MatchSequenceRepository sequences, ObjectMapper mapper) {
        this.ballQuery = ballQuery;
        this.matches = matches;
        this.sequences = sequences;
        this.mapper = mapper;
    }

    // ------------------------------------------------------------------ a fan connects

    @Override
    public void afterConnectionEstablished(WebSocketSession raw) throws Exception {
        var params = UriComponentsBuilder.fromUri(raw.getUri()).build().getQueryParams();
        String matchId = params.getFirst("matchId");
        if (matchId == null || !matches.existsById(matchId)) {
            raw.close(CloseStatus.POLICY_VIOLATION.withReason("Unknown matchId"));
            return;
        }
        WebSocketSession session = new ConcurrentWebSocketSessionDecorator(raw, SEND_TIME_LIMIT_MS, BUFFER_LIMIT_BYTES);
        Client client = new Client(matchId, session, startingSeq(matchId, params.getFirst("since")));

        bySession.put(raw.getId(), client);
        byMatch.computeIfAbsent(matchId, k -> ConcurrentHashMap.newKeySet()).add(client);   // 1. register FIRST
        catchUp(client);                                                                    // 2-4. replay, waiting box, live
    }

    private long startingSeq(String matchId, String sinceParam) {
        if (sinceParam != null) {
            try {
                return Math.max(0, Long.parseLong(sinceParam.trim()));
            } catch (NumberFormatException ignored) {
                // fall through: treat a broken value like "no since"
            }
        }
        return sequences.findById(matchId).map(MatchSequence::getLastSeq).orElse(0L);   // live only
    }

    private void catchUp(Client c) {
        try {
            long cursor = c.channel.lastSeq();
            while (true) {
                List<BallDto> page = ballQuery.since(c.matchId, cursor, REPLAY_PAGE);
                for (BallDto b : page) {
                    c.channel.replay(new Outbound(b.seq(), write(b)));
                }
                if (page.size() < REPLAY_PAGE) break;
                cursor = page.get(page.size() - 1).seq();
            }
            c.channel.finishReplay();
        } catch (Exception e) {
            log.warn("Replay failed for a fan of {}: {}", c.matchId, e.toString());
            c.close(CloseStatus.SERVER_ERROR);       // the fan reconnects with its last seq and tries again
        }
    }

    // ------------------------------------------------------------------ fan-out

    public void broadcastBall(BallDto ball) {
        publish(ball.matchId(), new Outbound(ball.seq(), write(ball)));
    }

    /** Chat, leaderboard, over results... Any record that carries its own "type" field. */
    public void broadcast(String matchId, Object message) {
        publish(matchId, new Outbound(null, write(message)));
    }

    private void publish(String matchId, Outbound out) {
        Set<Client> fans = byMatch.get(matchId);
        if (fans == null) return;
        for (Client c : fans) c.channel.live(out);
    }

    public int connectedFans(String matchId) {
        Set<Client> fans = byMatch.get(matchId);
        return fans == null ? 0 : fans.size();
    }

    private String write(Object o) {
        return mapper.writeValueAsString(o);
    }

    // ------------------------------------------------------------------ a fan leaves

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        remove(session.getId());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        remove(session.getId());
    }

    private void remove(String sessionId) {
        Client c = bySession.remove(sessionId);
        if (c == null) return;
        c.closed = true;
        Set<Client> fans = byMatch.get(c.matchId);
        if (fans != null) fans.remove(c);
    }

    @PreDestroy
    void shutdown() {
        senders.shutdownNow();
    }

    // ------------------------------------------------------------------ one connected fan

    private final class Client {
        final String matchId;
        final WebSocketSession session;
        final ClientChannel channel;
        final Queue<String> outbox = new ConcurrentLinkedQueue<>();
        final AtomicBoolean draining = new AtomicBoolean(false);
        volatile boolean closed;

        Client(String matchId, WebSocketSession session, long since) {
            this.matchId = matchId;
            this.session = session;
            this.channel = new ClientChannel(since, this::enqueue);
        }

        void enqueue(String json) {
            if (closed) return;
            outbox.add(json);
            schedule();
        }

        void schedule() {
            if (draining.compareAndSet(false, true)) {
                try {
                    senders.execute(this::drain);
                } catch (RuntimeException e) {      // pool is shutting down
                    draining.set(false);
                }
            }
        }

        /** One thread at a time empties this fan's outbox, so messages always leave in order. */
        void drain() {
            try {
                String msg;
                while (!closed && (msg = outbox.poll()) != null) {
                    session.sendMessage(new TextMessage(msg));
                }
            } catch (Exception e) {                 // too slow, or the connection broke
                close(CloseStatus.SESSION_NOT_RELIABLE);
            } finally {
                draining.set(false);
                if (!closed && !outbox.isEmpty()) schedule();
            }
        }

        void close(CloseStatus status) {
            closed = true;
            try {
                session.close(status);
            } catch (Exception ignored) {
                // already gone
            }
            remove(session.getId());
        }
    }
    public int getViewersPerMatch(String matchId) {

        Set<Client> fans = byMatch.get(matchId);

        if (fans == null) {
            return 0;
        }

        return fans.size();
    }
}
