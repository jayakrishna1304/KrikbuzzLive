
package org.example.krikbuzzlive.realtime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Reconnection and message-ordering algorithm for one WebSocket client.
 *
 * 1. Register the client before starting database replay.
 * 2. Queue live messages while replay is in progress.
 * 3. Replay missed balls from the database in sequence order.
 * 4. Flush queued live messages after replay.
 * 5. Ignore duplicate or older ball sequence numbers.
 *
 * Non-ball messages have seq == null and are not deduplicated.
 */
public class ClientChannel {

    public record Outbound(Long seq, String json) {}

    private final Consumer<String> sink;

    private final List<Outbound> waitingBox =
            new ArrayList<>();

    private long lastSeq;

    private boolean replaying = true;

    public ClientChannel(long since, Consumer<String> sink) {
        this.lastSeq = since;
        this.sink = sink;
    }

    /**
     * Receives a newly published live message.
     */
    public synchronized void live(Outbound outbound) {

        if (replaying) {
            waitingBox.add(outbound);
        } else {
            deliver(outbound);
        }
    }

    /**
     * Delivers a message retrieved from database replay.
     */
    public synchronized void replay(Outbound outbound) {
        deliver(outbound);
    }

    /**
     * Finishes replay and switches to live mode.
     */
    public synchronized void finishReplay() {

        // Preserve ball sequence ordering.
        waitingBox.sort(
                Comparator.comparing(
                        Outbound::seq,
                        Comparator.nullsLast(Long::compareTo)
                )
        );

        for (Outbound outbound : waitingBox) {
            deliver(outbound);
        }

        waitingBox.clear();

        replaying = false;
    }

    /**
     * Returns the latest delivered ball sequence.
     */
    public synchronized long lastSeq() {
        return lastSeq;
    }

    /**
     * Indicates whether database replay is active.
     */
    public synchronized boolean isReplaying() {
        return replaying;
    }

    /**
     * Sends a message while avoiding duplicate balls.
     */
    private void deliver(Outbound outbound) {

        if (outbound == null) {
            return;
        }

        if (outbound.seq() != null) {

            if (outbound.seq() <= lastSeq) {
                return;
            }

            lastSeq = outbound.seq();
        }

        sink.accept(outbound.json());
    }
}
