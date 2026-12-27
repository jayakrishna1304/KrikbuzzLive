
package org.example.krikbuzzlive.ai;

import org.example.krikbuzzlive.match.BallDto;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class AiCommentaryService {

    private final ChatClient chatClient;

    public AiCommentaryService(
            @Qualifier("geminiCommentaryClient")
            ChatClient chatClient
    ) {
        this.chatClient = chatClient;
    }

    public String generateCommentary(BallDto ball) {

        String ballContext = """
                Match ID: %s
                Innings: %d
                Over: %d
                Ball: %d
                Striker: %s
                Bowler: %s
                Batsman runs: %d
                Extras: %d
                Delivery total runs: %d
                Extra type: %s
                Legal delivery: %s
                Wicket: %s
                Wicket type: %s
                """.formatted(
                ball.matchId(),
                ball.innings(),
                ball.over() + 1,
                ball.ball(),
                ball.striker(),
                ball.bowler(),
                ball.batsmanRuns(),
                ball.extras(),
                ball.totalRuns(),
                ball.extraType(),
                ball.legal(),
                ball.wicket(),
                ball.wicketType() == null
                        ? "N/A"
                        : ball.wicketType()
        );

        String result = chatClient.prompt()
                .system("""
                        You are Krikbuzz Live's professional cricket commentator.

                        Generate exactly one short, natural commentary sentence
                        based only on the supplied delivery information.

                        Rules:
                        1. Never invent scores, statistics or match situations.
                        2. Never claim a boundary unless delivery data supports it.
                        3. Mention a wicket only when wicket is true.
                        4. Never invent the current innings score.
                        5. Never invent fielding actions or shot locations.
                        6. Keep commentary exciting but factual.
                        7. Maximum 25 words.
                        8. Return only the commentary sentence.
                        """)
                .user(ballContext)
                .call()
                .content();

        if (result == null || result.isBlank()) {
            throw new IllegalStateException(
                    "Gemini returned empty commentary"
            );
        }

        return result.trim();
    }
}
