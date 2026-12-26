
package org.example.krikbuzzlive.prediction;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OverResultRepository extends JpaRepository<OverResult, Long> {

    boolean existsByMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
            String matchId,
            int cycleNumber,
            int inningsNumber,
            int overNumber
    );
}
