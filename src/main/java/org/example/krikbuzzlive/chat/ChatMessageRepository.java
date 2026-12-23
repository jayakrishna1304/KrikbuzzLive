package org.example.krikbuzzlive.chat;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByMatchIdAndModerationStatusOrderByIdDesc(String matchId, ModerationStatus status, Pageable pageable);

    List<ChatMessage> findByMatchIdAndModerationStatusAndIdGreaterThanOrderByIdAsc(String matchId, ModerationStatus status,
                                                                                   Long afterId, Pageable pageable);
}
