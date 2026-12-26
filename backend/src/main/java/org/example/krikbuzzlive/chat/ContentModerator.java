package org.example.krikbuzzlive.chat;

/**
 * Decides whether a chat message may be shown. Today: keyword rules.
 * Next step: an AI implementation marked @Primary that falls back to the keyword rules when the AI is slow or down.
 */
public interface ContentModerator {
    ModerationResult check(String text);
}
