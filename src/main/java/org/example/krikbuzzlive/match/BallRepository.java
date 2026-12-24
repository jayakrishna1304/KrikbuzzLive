package org.example.krikbuzzlive.match;

import java.util.List;
import java.util.Optional;

import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BallRepository extends JpaRepository<Ball, Long> {

    /** THE replay query. Used by GET /balls?since= and (next step) by the WebSocket reconnect. */
    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, long seq);

    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, long seq, Pageable pageable);

    List<Ball> findByInningsIdOrderBySeqAsc(Long inningsId);
    /** The newest ball of an innings: tells us which over is in progress. */
    Optional<Ball> findTopByInningsIdOrderBySeqDesc(Long inningsId);

    /** Every run in an over: bat runs, wides, no-balls, byes. Used to score predictions. */
    @Query("select coalesce(sum(b.totalRuns), 0) from Ball b where b.inningsId = :inningsId and b.overNumber = :over")
    Long sumRunsInOver(@Param("inningsId") Long inningsId, @Param("over") int over);
}
