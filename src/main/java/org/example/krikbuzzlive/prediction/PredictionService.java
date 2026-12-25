
package org.example.krikbuzzlive.prediction;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.example.krikbuzzlive.match.Match;
import org.example.krikbuzzlive.match.MatchFormat;
import org.example.krikbuzzlive.match.MatchInnings;
import org.example.krikbuzzlive.match.MatchInningsRepository;
import org.example.krikbuzzlive.match.MatchRepository;
import org.example.krikbuzzlive.match.BallRepository;
import org.example.krikbuzzlive.match.InningsStatus;
import org.example.krikbuzzlive.match.MatchSequenceRepository;
import org.example.krikbuzzlive.match.engine.ScoreboardMath;

import org.example.krikbuzzlive.prediction.PredictionWindow.Snapshot;
import org.example.krikbuzzlive.prediction.PredictionWindow.Target;
import org.example.krikbuzzlive.prediction.PredictionWindow.Verdict;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PredictionService {

    private final PredictionRepository predictions;
    private final OverResultRepository overResults;
    private final MatchRepository matches;
    private final MatchInningsRepository inningsRepo;
    private final BallRepository balls;
    private final MatchSequenceRepository sequences;

    // ------------------------------------------------------------------ submit

    @Transactional
    public PredictionResponse submit(String matchId, Long userId, PredictionRequest req) {

        if (!PredictionWindow.BUCKETS.contains(req.bucket())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "bucket must be one of 0-5, 6-10, 11+"
            );
        }

        Match match = matchOrThrow(matchId);

        // Take the match's seq lock.
        // A ball being saved holds it, so prediction submission cannot race with ball recording.
        sequences.lockById(matchId);

        Verdict verdict = PredictionWindow.check(
                req.cycleNumber(),
                req.innings(),
                req.over(),
                snapshot(match)
        );

        switch (verdict) {
            case INVALID ->
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid innings or over"
                    );

            case TOO_FAR_AHEAD ->
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "That innings has not started yet"
                    );

            case LOCKED ->
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Predictions are locked: that over has already started"
                    );

            case OPEN -> {
                // Prediction is allowed.
            }
        }

        if (predictions.existsByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                userId,
                matchId,
                req.cycleNumber(),
                req.innings(),
                req.over()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already predicted this over"
            );
        }

        Prediction p = new Prediction();
        p.setUserId(userId);
        p.setMatchId(matchId);
        p.setCycleNumber(req.cycleNumber());
        p.setInningsNumber(req.innings());
        p.setOverNumber(req.over());
        p.setBucket(req.bucket());

        try {
            return PredictionResponse.from(predictions.saveAndFlush(p));
        } catch (DataIntegrityViolationException e) {
            // The unique key is the last line of defence.
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already predicted this over"
            );
        }
    }

    // ------------------------------------------------------------------ read

    @Transactional(readOnly = true)
    public NextOverResponse next(String matchId, Long userId) {

        Match match = matchOrThrow(matchId);

        Target t = PredictionWindow.next(snapshot(match));

        String mine = predictions
                .findByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        userId,
                        matchId,
                        t.cycle(),
                        t.innings(),
                        t.over()
                )
                .stream()
                .findFirst()
                .map(Prediction::getBucket)
                .orElse(null);

        return new NextOverResponse(
                matchId,
                t.cycle(),
                t.innings(),
                t.over(),
                true,
                PredictionWindow.BUCKETS,
                mine
        );
    }

    @Transactional(readOnly = true)
    public List<PredictionResponse> mine(String matchId, Long userId) {

        matchOrThrow(matchId);

        return predictions
                .findTop30ByUserIdAndMatchIdOrderByIdDesc(userId, matchId)
                .stream()
                .map(PredictionResponse::from)
                .toList();
    }

    public List<LeaderboardEntry> leaderboard(String matchId, int limit) {

        List<Object[]> rows = predictions.leaderboard(
                matchId,
                Math.min(Math.max(limit, 1), 200)
        );

        List<LeaderboardEntry> out = new ArrayList<>();

        int rank = 0;
        long prevPoints = -1;
        long prevExact = -1;

        for (int i = 0; i < rows.size(); i++) {

            Object[] r = rows.get(i);

            long points = ((Number) r[2]).longValue();
            long exact = ((Number) r[4]).longValue();

            if (points != prevPoints || exact != prevExact) {
                rank = i + 1;
            }

            prevPoints = points;
            prevExact = exact;

            out.add(new LeaderboardEntry(
                    rank,
                    ((Number) r[0]).longValue(),
                    (String) r[1],
                    points,
                    ((Number) r[3]).longValue(),
                    exact
            ));
        }

        return out;
    }

    // ------------------------------------------------------------------ scoring

    /**
     * Called when an over's 6th legal ball is saved.
     * Runs in its own transaction because it is triggered from an after-commit listener.
     * Safe to call twice: over_results is unique.
     * Returns the over result, or null if it was already scored.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OverResult scoreOver(
            String matchId,
            int cycleNumber,
            int inningsNumber,
            int over
    ) {

        if (overResults.existsByMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                matchId,
                cycleNumber,
                inningsNumber,
                over
        )) {
            return null;
        }

        MatchInnings in = inningsRepo
                .findByMatchIdAndCycleNumberAndInningsNumber(
                        matchId,
                        cycleNumber,
                        inningsNumber
                )
                .orElse(null);

        if (in == null) {
            return null;
        }

        int runs = balls.sumRunsInOver(in.getId(), over).intValue();
        String bucket = ScoreboardMath.bucketFor(runs);

        OverResult result = new OverResult();
        result.setMatchId(matchId);
        result.setCycleNumber(cycleNumber);
        result.setInningsNumber(inningsNumber);
        result.setOverNumber(over);
        result.setActualRuns(runs);
        result.setActualBucket(bucket);

        overResults.save(result);

        for (Prediction p : predictions
                .findByMatchIdAndCycleNumberAndInningsNumberAndOverNumberAndStatus(
                        matchId,
                        cycleNumber,
                        inningsNumber,
                        over,
                        PredictionStatus.PENDING
                )) {

            p.setPoints(
                    ScoreboardMath.predictionPoints(p.getBucket(), bucket)
            );

            p.setStatus(PredictionStatus.SCORED);
            p.setScoredAt(Instant.now());
        }

        return result;
    }

    // ------------------------------------------------------------------ helpers

    private Match matchOrThrow(String matchId) {

        return matches.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Match not found"
                ));
    }

    private Snapshot snapshot(Match match) {

        Optional<MatchInnings> latest = inningsRepo
                .findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc(
                        match.getId()
                );

        if (latest.isEmpty()) {
            return new Snapshot(
                    0,
                    0,
                    false,
                    0,
                    match.getFormat() == MatchFormat.ODI ? 50 : 20
            );
        }

        MatchInnings in = latest.get();

        int nextOver = balls.findTopByInningsIdOrderBySeqDesc(in.getId())
                .map(b -> b.getOverNumber() + 1)
                .orElse(0);

        int maxOvers = in.getMaxOvers() == null
                ? 20
                : in.getMaxOvers();

        return new Snapshot(
                in.getCycleNumber(),
                in.getInningsNumber(),
                in.getStatus() == InningsStatus.LIVE,
                nextOver,
                maxOvers
        );
    }
}
