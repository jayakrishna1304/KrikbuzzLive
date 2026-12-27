package org.example.krikbuzzlive.ai.question;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MatchQuestionRequest(
        @NotBlank
        @Size(max = 500)
        String question
) {}