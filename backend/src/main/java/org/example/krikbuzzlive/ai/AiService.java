package org.example.krikbuzzlive.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiService {

    private final ChatClient chatClient;

    public String generateResponse(String question) {

        return chatClient.prompt()
                .system("""
                    You are Krikbuzz Live's AI cricket assistant.

                    Answer clearly and naturally.
                    Be friendly and concise.
                    Do not invent cricket statistics.
                    """)
                .user(question)
                .call()
                .content();
    }
}