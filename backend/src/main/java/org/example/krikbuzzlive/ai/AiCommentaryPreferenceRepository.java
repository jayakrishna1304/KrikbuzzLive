
package org.example.krikbuzzlive.ai;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface AiCommentaryPreferenceRepository
        extends MongoRepository<AiCommentaryPreference, Long> {
}
