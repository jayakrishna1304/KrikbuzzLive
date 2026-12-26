package org.example.krikbuzzlive.match;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatchSequenceRepository extends JpaRepository<MatchSequence, String> {

    /** SELECT ... FOR UPDATE: two writers can never hand out the same seq. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from MatchSequence s where s.matchId = :matchId")
    Optional<MatchSequence> lockById(@Param("matchId") String matchId);
}
