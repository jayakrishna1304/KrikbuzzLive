package org.example.krikbuzzlive.ai;

import jakarta.validation.constraints.NotNull;

public record AiCommentarySettingsRequest(
        @NotNull Boolean enabled
) {}