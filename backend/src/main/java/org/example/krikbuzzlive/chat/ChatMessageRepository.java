
package org.example.krikbuzzlive.chat;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage>
    findByMatchIdAndCycleNumberAndModerationStatusOrderByIdDesc(
            String matchId,
            int cycleNumber,
            ModerationStatus status,
            Pageable pageable
    );

    List<ChatMessage>
    findByMatchIdAndCycleNumberAndModerationStatusAndIdGreaterThanOrderByIdAsc(
            String matchId,
            int cycleNumber,
            ModerationStatus status,
            Long afterId,
            Pageable pageable
    );
}
