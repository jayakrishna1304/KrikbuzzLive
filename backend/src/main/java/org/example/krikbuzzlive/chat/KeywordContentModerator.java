package org.example.krikbuzzlive.chat;

import org.springframework.stereotype.Component;

@Component
public class KeywordContentModerator implements ContentModerator {

    @Override
    public ModerationResult check(String text) {
        return ModerationRules.check(text);
    }
}
