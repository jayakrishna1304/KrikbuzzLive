package org.example.krikbuzzlive.chat;

public record ModerationResult(boolean blocked, String reason) {
    public static ModerationResult ok() {
        return new ModerationResult(false, null);
    }

    public static ModerationResult blocked(String reason) {
        return new ModerationResult(true, reason);
    }
}
