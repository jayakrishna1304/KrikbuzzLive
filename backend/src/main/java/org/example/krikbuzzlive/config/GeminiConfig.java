
package org.example.krikbuzzlive.config;

import com.google.genai.gaos.models.environments.Environment;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
//import org.springframework.core.env.Environment;
import org.springframework.boot.ApplicationRunner;

@Configuration
public class GeminiConfig {

    // Keep Groq as the default model for existing services.
    @Bean
    @Primary
    public ChatModel primaryChatModel(
            OpenAiChatModel openAiChatModel) {
        return openAiChatModel;
    }

    // Explicit Gemini client for ball commentary.
    @Bean("geminiCommentaryClient")
    public ChatClient geminiCommentaryClient(
            GoogleGenAiChatModel geminiChatModel) {

        return ChatClient.builder(geminiChatModel)
                .build();
    }
    @Bean
    public ApplicationRunner geminiKeyCheck(
            @Value("${spring.ai.google.genai.api-key:}") String apiKey) {

        return args -> {
            System.out.println("Gemini key present: "
                    + !apiKey.isBlank());
            System.out.println("Gemini key length: "
                    + apiKey.length());
        };
    }

}
