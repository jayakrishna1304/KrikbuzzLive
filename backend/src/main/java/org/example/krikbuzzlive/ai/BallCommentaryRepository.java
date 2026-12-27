package org.example.krikbuzzlive.ai;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface BallCommentaryRepository
        extends MongoRepository<BallCommentary, String> {

    List<BallCommentary>
    findByMatchIdAndBallSeqGreaterThanOrderByBallSeqAsc(
            String matchId,
            long ballSeq
    );
}