package org.example.krikbuzzlive.common;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** "At most N events per window" per key, counted over a SLIDING window. Pure Java. */
public class SlidingWindowLimiter {

    private final Map<String, Deque<Long>> events = new ConcurrentHashMap<>();
    private final LongSupplier clockMillis;

    public SlidingWindowLimiter(LongSupplier clockMillis) {
        this.clockMillis = clockMillis;
    }

    public boolean tryAcquire(String key, int maxEvents, long windowMillis) {
        long now = clockMillis.getAsLong();
        Deque<Long> q = events.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() >= windowMillis) q.pollFirst();
            if (q.size() >= maxEvents) return false;
            q.addLast(now);
            return true;
        }
    }

    /** Forget keys that have been quiet for a while, so memory does not grow forever. */
    public void purge(long maxAgeMillis) {
        long now = clockMillis.getAsLong();
        events.forEach((key, q) -> {
            synchronized (q) {
                while (!q.isEmpty() && now - q.peekFirst() >= maxAgeMillis) q.pollFirst();
                if (q.isEmpty()) events.remove(key, q);
            }
        });
    }

    public int trackedKeys() {
        return events.size();
    }
}
