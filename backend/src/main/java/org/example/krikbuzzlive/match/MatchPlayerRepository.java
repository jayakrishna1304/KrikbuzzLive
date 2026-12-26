package org.example.krikbuzzlive.match;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchPlayerRepository extends JpaRepository<MatchPlayer, Long> {
    List<MatchPlayer> findByMatchIdOrderByBattingOrderAsc(String matchId);
}
