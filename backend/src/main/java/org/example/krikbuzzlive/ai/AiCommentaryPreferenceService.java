
package org.example.krikbuzzlive.ai;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiCommentaryPreferenceService {

    private final AiCommentaryPreferenceRepository repository;

    public boolean isEnabled(Long userId) {

        if (userId == null) {
            return false;
        }

        return repository.findById(userId)
                .map(AiCommentaryPreference::isEnabled)
                .orElse(false);
    }

    public boolean updatePreference(Long userId, boolean enabled) {

        AiCommentaryPreference preference =
                repository.findById(userId)
                        .orElseGet(() -> {
                            AiCommentaryPreference p =
                                    new AiCommentaryPreference();
                            p.setUserId(userId);
                            return p;
                        });

        preference.setEnabled(enabled);
        preference.setUpdatedAt(Instant.now());

        return repository.save(preference).isEnabled();
    }
}
