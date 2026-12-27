
package org.example.krikbuzzlive.ai;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "ai_commentary_preferences")
public class AiCommentaryPreference {

    // Use the existing MySQL user ID as the MongoDB document ID.
    @Id
    private Long userId;

    private boolean enabled = false;

    private Instant updatedAt = Instant.now();
}
