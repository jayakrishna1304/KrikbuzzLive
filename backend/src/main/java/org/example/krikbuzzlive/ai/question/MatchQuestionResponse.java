package org.example.krikbuzzlive.ai.question;

public record MatchQuestionResponse(
        String matchId,
        String question,
        String answer
) {}