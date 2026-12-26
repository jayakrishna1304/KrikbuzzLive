package org.example.krikbuzzlive.common;

import java.time.Duration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InMemoryRateLimiter implements RateLimiter {

    private final SlidingWindowLimiter limiter = new SlidingWindowLimiter(System::currentTimeMillis);

    @Override
    public boolean tryAcquire(String key, int maxEvents, Duration window) {
        return limiter.tryAcquire(key, maxEvents, window.toMillis());
    }

    @Scheduled(fixedDelay = 60_000)
    void purge() {
        limiter.purge(120_000);
    }
}
