
package org.example.krikbuzzlive.ai;

import lombok.RequiredArgsConstructor;
import org.example.krikbuzzlive.ai.AiCommentaryPreferenceService;
import org.example.krikbuzzlive.realtime.BallHub;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai-commentary/preference")
@RequiredArgsConstructor
public class AiCommentaryPreferenceController {

    private final AiCommentaryPreferenceService preferenceService;
    private final BallHub ballHub;

    @GetMapping
    public PreferenceResponse getPreference(Authentication authentication) {

        Long userId = getUserId(authentication);

        return new PreferenceResponse(
                preferenceService.isEnabled(userId)
        );
    }

    @PutMapping
    public PreferenceResponse updatePreference(
            Authentication authentication,
            @RequestBody PreferenceRequest request
    ) {
        Long userId = getUserId(authentication);

        boolean enabled = preferenceService.updatePreference(
                userId,
                request.enabled()
        );

        // Update all active WebSocket connections for this user.
        ballHub.updateCommentaryPreference(userId, enabled);

        return new PreferenceResponse(enabled);
    }

    private Long getUserId(Authentication authentication) {

        if (authentication == null ||
                !(authentication.getPrincipal() instanceof Number userId)) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "Authenticated user ID not found"
            );
        }

        return userId.longValue();
    }

    public record PreferenceRequest(boolean enabled) {}

    public record PreferenceResponse(boolean enabled) {}
}
