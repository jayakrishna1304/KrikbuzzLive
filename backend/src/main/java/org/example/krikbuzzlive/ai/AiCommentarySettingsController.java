package org.example.krikbuzzlive.ai;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/ai-settings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AiCommentarySettingsController {

    private final AiCommentarySettings settings;

    // Get current commentary setting
    @GetMapping("/commentary")
    public ResponseEntity<AiCommentarySettingsResponse> getSettings() {

        boolean enabled = settings.isEnabled();

        return ResponseEntity.ok(
                new AiCommentarySettingsResponse(
                        enabled,
                        enabled
                                ? "AI commentary is enabled"
                                : "AI commentary is disabled"
                )
        );
    }

    // Enable or disable commentary
    @PutMapping("/commentary")
    public ResponseEntity<AiCommentarySettingsResponse> updateSettings(
            @Valid @RequestBody AiCommentarySettingsRequest request
    ) {

        boolean enabled = request.enabled();

        settings.setEnabled(enabled);

        return ResponseEntity.ok(
                new AiCommentarySettingsResponse(
                        enabled,
                        enabled
                                ? "AI commentary enabled successfully"
                                : "AI commentary disabled successfully"
                )
        );
    }
}