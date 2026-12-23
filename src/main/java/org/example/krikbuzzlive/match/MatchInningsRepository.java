package org.example.krikbuzzlive.match;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchInningsRepository extends JpaRepository<MatchInnings, Long> {
    Optional<MatchInnings> findTopByMatchIdOrderByInningsNumberDesc(String matchId);
    Optional<MatchInnings> findByMatchIdAndInningsNumber(String matchId, int inningsNumber);
}
