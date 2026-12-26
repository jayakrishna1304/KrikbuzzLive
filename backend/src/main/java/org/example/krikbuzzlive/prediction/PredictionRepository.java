
package org.example.krikbuzzlive.prediction;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    boolean existsByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
            Long userId,
            String matchId,
            int cycleNumber,
            int inningsNumber,
            int overNumber
    );

    List<Prediction> findByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
            Long userId,
            String matchId,
            int cycleNumber,
            int inningsNumber,
            int overNumber
    );

    List<Prediction> findByMatchIdAndCycleNumberAndInningsNumberAndOverNumberAndStatus(
            String matchId,
            int cycleNumber,
            int inningsNumber,
            int overNumber,
            PredictionStatus status
    );

    List<Prediction> findTop30ByUserIdAndMatchIdOrderByIdDesc(
            Long userId,
            String matchId
    );

    /**
     * Reads the v_leaderboard view created by krikbuzz_schema.sql.
     */
    @Query(
            nativeQuery = true,
            value = "select user_id, user_name, total_points, overs_scored, exact_hits "
                    + "from v_leaderboard "
                    + "where match_id = :matchId "
                    + "order by total_points desc, exact_hits desc, user_name asc "
                    + "limit :lim"
    )
    List<Object[]> leaderboard(
            @Param("matchId") String matchId,
            @Param("lim") int limit
    );
}
