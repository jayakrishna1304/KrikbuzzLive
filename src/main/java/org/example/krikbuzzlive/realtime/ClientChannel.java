package org.example.krikbuzzlive.realtime;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The reconnect algorithm for ONE fan. Pure Java, no Spring, fully unit-tested.
 *
 *  1. The hub registers the channel FIRST, so every new message is offered to live().
 *  2. While replaying, live() puts messages in the "waiting box" instead of sending them.
 *  3. The hub reads the missed balls from MySQL and feeds them, in order, to replay().
 *  4. finishReplay() sends the waiting box (skipping balls already sent) and switches to live mode.
 *
 * Balls carry a seq. Anything with seq <= lastSeq is a duplicate and is dropped.
 * Non-ball messages (chat, leaderboard...) have seq == null and are never dropped.
 */
public class ClientChannel {

    public record Outbound(Long seq, String json) {}

    private final Consumer<String> sink;
    private final List<Outbound> waitingBox = new ArrayList<>();
    private long lastSeq;
    private boolean replaying = true;

    public ClientChannel(long since, Consumer<String> sink) {
        this.lastSeq = since;
        this.sink = sink;
    }

    /** A new message just happened. */
    public synchronized void live(Outbound o) {
        if (replaying) waitingBox.add(o);
        else deliver(o);
    }

    /** A message read back from the database during catch-up. */
    public synchronized void replay(Outbound o) {
        deliver(o);
    }

    public synchronized void finishReplay() {
        for (Outbound o : waitingBox) deliver(o);
        waitingBox.clear();
        replaying = false;
    }

    public synchronized long lastSeq() {
        return lastSeq;
    }

    public synchronized boolean isReplaying() {
        return replaying;
    }

    private void deliver(Outbound o) {
        if (o.seq() != null) {
            if (o.seq() <= lastSeq) return;      // duplicate or older than what the fan already has
            lastSeq = o.seq();
        }
        sink.accept(o.json());
    }
}
