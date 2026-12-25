package org.example.krikbuzzlive.match;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchInningsRepository
        extends JpaRepository<MatchInnings, Long> {

    Optional<MatchInnings>
    findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc(String matchId);

    Optional<MatchInnings>
    findByMatchIdAndCycleNumberAndInningsNumber(
            String matchId,
            int cycleNumber,
            int inningsNumber
    );
}