package org.example.krikbuzzlive.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class AiCommentarySettings {

    private final AtomicBoolean enabled;

    public AiCommentarySettings(
            @Value("${krikbuzz.ai.commentary.enabled:false}")
            boolean initialEnabled
    ) {
        this.enabled = new AtomicBoolean(initialEnabled);
    }

    public boolean isEnabled() {
        return enabled.get();
    }

    public void setEnabled(boolean enabled) {
        this.enabled.set(enabled);
    }
}