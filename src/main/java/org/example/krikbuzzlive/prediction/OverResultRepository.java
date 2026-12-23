package org.example.krikbuzzlive.prediction;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OverResultRepository extends JpaRepository<OverResult, Long> {
    boolean existsByMatchIdAndInningsNumberAndOverNumber(String matchId, int inningsNumber, int overNumber);
}
