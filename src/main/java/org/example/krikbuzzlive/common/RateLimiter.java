package org.example.krikbuzzlive.common;

import java.time.Duration;

/** "May this key do one more thing right now?" In memory today; a Redis version replaces it for 2+ servers. */
public interface RateLimiter {
    boolean tryAcquire(String key, int maxEvents, Duration window);
}
