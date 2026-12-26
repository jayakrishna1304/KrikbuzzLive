
package org.example.krikbuzzlive.prediction;

import org.example.krikbuzzlive.match.*;
import org.example.krikbuzzlive.match.engine.ScoreboardMath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PredictionServiceTest {

    @Mock
    private PredictionRepository predictions;

    @Mock
    private OverResultRepository overResults;

    @Mock
    private MatchRepository matches;

    @Mock
    private MatchInningsRepository inningsRepo;

    @Mock
    private BallRepository balls;

    @Mock
    private MatchSequenceRepository sequences;

    @InjectMocks
    private PredictionService service;

    private Match match;

    @BeforeEach
    void setUp() {
        match = new Match();
        match.setId("demo");
        match.setFormat(MatchFormat.T20);
    }

    private void mockMatch() {
        when(matches.findById("demo")).thenReturn(Optional.of(match));
    }

    private MatchInnings innings(
            int cycle,
            int number,
            InningsStatus status,
            Integer maxOvers
    ) {
        MatchInnings in = new MatchInnings();
        in.setId(10L);
        in.setMatchId("demo");
        in.setCycleNumber(cycle);
        in.setInningsNumber(number);
        in.setStatus(status);
        in.setMaxOvers(maxOvers);
        return in;
    }

    private PredictionRequest request(int cycle, int innings, int over, String bucket) {
        return new PredictionRequest(cycle, innings, over, bucket);
    }

    private void mockFirstInningsNotStarted() {
        when(inningsRepo
                .findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.empty());
    }

    private void mockLiveFirstInnings() {
        MatchInnings in = innings(1, 1, InningsStatus.LIVE, 20);

        when(inningsRepo
                .findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(in));

        when(balls.findTopByInningsIdOrderBySeqDesc(10L))
                .thenReturn(Optional.empty());
    }

    private Prediction savedPrediction() {
        Prediction p = new Prediction();
        p.setId(1L);
        p.setUserId(101L);
        p.setMatchId("demo");
        p.setCycleNumber(1);
        p.setInningsNumber(1);
        p.setOverNumber(0);
        p.setBucket("0-5");
        p.setCreatedAt(Instant.now());
        return p;
    }

    // -------------------- submit --------------------

    @Test
    void submit_shouldSavePredictionWhenWindowIsOpen() {
        mockMatch();
        mockFirstInningsNotStarted();

        when(predictions
                .existsByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        101L, "demo", 1, 1, 0))
                .thenReturn(false);

        when(predictions.saveAndFlush(any(Prediction.class)))
                .thenAnswer(invocation -> {
                    Prediction p = invocation.getArgument(0);
                    p.setId(1L);
                    p.setCreatedAt(Instant.now());
                    return p;
                });

        PredictionResponse response = service.submit(
                "demo", 101L, request(1, 1, 0, "0-5"));

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("demo", response.matchId());
        assertEquals(1, response.cycleNumber());
        assertEquals(1, response.innings());
        assertEquals(0, response.over());
        assertEquals("0-5", response.bucket());

        verify(sequences).lockById("demo");
        verify(predictions).saveAndFlush(any(Prediction.class));
    }

    @Test
    void submit_shouldRejectInvalidBucket() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.submit("demo", 101L,
                        request(1, 1, 0, "7-10"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(matches, sequences);
    }

    @Test
    void submit_shouldThrowWhenMatchDoesNotExist() {
        when(matches.findById("demo")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.submit("demo", 101L,
                        request(1, 1, 0, "0-5"))
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(sequences);
    }

    @Test
    void submit_shouldRejectAlreadyPredictedOver() {
        mockMatch();
        mockFirstInningsNotStarted();

        when(predictions
                .existsByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        101L, "demo", 1, 1, 0))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.submit("demo", 101L,
                        request(1, 1, 0, "0-5"))
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(predictions, never()).saveAndFlush(any());
    }

    @Test
    void submit_shouldConvertDuplicateDatabaseViolationToConflict() {
        mockMatch();
        mockFirstInningsNotStarted();

        when(predictions
                .existsByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        101L, "demo", 1, 1, 0))
                .thenReturn(false);

        when(predictions.saveAndFlush(any(Prediction.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.submit("demo", 101L,
                        request(1, 1, 0, "0-5"))
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void submit_shouldRejectInvalidOver() {
        mockMatch();
        mockFirstInningsNotStarted();

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.submit("demo", 101L,
                        request(1, 1, 20, "0-5"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(predictions, never()).saveAndFlush(any());
    }

    @Test
    void submit_shouldRejectFutureInnings() {
        mockMatch();
        mockFirstInningsNotStarted();

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.submit("demo", 101L,
                        request(1, 2, 0, "0-5"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void submit_shouldRejectLockedOver() {
        mockMatch();

        MatchInnings in = innings(1, 1, InningsStatus.LIVE, 20);

        when(inningsRepo
                .findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(in));

        Ball latestBall = new Ball();
        latestBall.setOverNumber(0);

        when(balls.findTopByInningsIdOrderBySeqDesc(10L))
                .thenReturn(Optional.of(latestBall));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.submit("demo", 101L,
                        request(1, 1, 0, "0-5"))
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(predictions, never()).saveAndFlush(any());
    }

    // -------------------- next --------------------

    @Test
    void next_shouldReturnFirstOverWhenNoInningsExists() {
        mockMatch();
        mockFirstInningsNotStarted();

        when(predictions
                .findByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        101L, "demo", 1, 1, 0))
                .thenReturn(List.of());

        NextOverResponse response = service.next("demo", 101L);

        assertEquals("demo", response.matchId());
        assertEquals(1, response.cycleNumber());
        assertEquals(1, response.innings());
        assertEquals(0, response.over());
        assertTrue(response.open());
        assertEquals(PredictionWindow.BUCKETS, response.buckets());
        assertNull(response.myBucket());
    }

    @Test
    void next_shouldReturnMyExistingBucket() {
        mockMatch();
        mockFirstInningsNotStarted();

        when(predictions
                .findByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        101L, "demo", 1, 1, 0))
                .thenReturn(List.of(savedPrediction()));

        NextOverResponse response = service.next("demo", 101L);

        assertEquals("0-5", response.myBucket());
    }

    @Test
    void next_shouldReturnNextOverForLiveInnings() {
        mockMatch();
        mockLiveFirstInnings();

        when(predictions
                .findByUserIdAndMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        101L, "demo", 1, 1, 0))
                .thenReturn(List.of());

        NextOverResponse response = service.next("demo", 101L);

        assertEquals(1, response.cycleNumber());
        assertEquals(1, response.innings());
        assertEquals(0, response.over());
    }

    @Test
    void next_shouldThrowWhenMatchDoesNotExist() {
        when(matches.findById("demo")).thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> service.next("demo", 101L)
        );
    }

    // -------------------- mine --------------------

    @Test
    void mine_shouldReturnUserPredictions() {
        mockMatch();

        when(predictions.findTop30ByUserIdAndMatchIdOrderByIdDesc(101L, "demo"))
                .thenReturn(List.of(savedPrediction()));

        List<PredictionResponse> result = service.mine("demo", 101L);

        assertEquals(1, result.size());
        assertEquals("demo", result.get(0).matchId());
        assertEquals("0-5", result.get(0).bucket());
    }

    @Test
    void mine_shouldReturnEmptyListWhenNoPredictionsExist() {
        mockMatch();

        when(predictions.findTop30ByUserIdAndMatchIdOrderByIdDesc(101L, "demo"))
                .thenReturn(List.of());

        List<PredictionResponse> result = service.mine("demo", 101L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void mine_shouldThrowWhenMatchDoesNotExist() {
        when(matches.findById("demo")).thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> service.mine("demo", 101L)
        );

        verify(predictions, never())
                .findTop30ByUserIdAndMatchIdOrderByIdDesc(anyLong(), anyString());
    }

    // -------------------- leaderboard --------------------

    @Test
    void leaderboard_shouldBuildRankedEntries() {
        when(predictions.leaderboard("demo", 10)).thenReturn(List.of(
                new Object[]{101L, "Jaya", 100L, 5L, 3L},
                new Object[]{102L, "Ram", 80L, 5L, 2L}
        ));

        List<LeaderboardEntry> result = service.leaderboard("demo", 10);

        assertEquals(2, result.size());
        assertEquals(1, result.get(0).rank());
        assertEquals(101L, result.get(0).userId());
        assertEquals("Jaya", result.get(0).name());
        assertEquals(100L, result.get(0).points());
        assertEquals(2, result.get(1).rank());
    }

    @Test
    void leaderboard_shouldShareRankForEqualPointsAndExactHits() {
        when(predictions.leaderboard("demo", 10)).thenReturn(List.of(
                new Object[]{101L, "Jaya", 100L, 5L, 3L},
                new Object[]{102L, "Ram", 100L, 6L, 3L},
                new Object[]{103L, "Sam", 80L, 4L, 1L}
        ));

        List<LeaderboardEntry> result = service.leaderboard("demo", 10);

        assertEquals(1, result.get(0).rank());
        assertEquals(1, result.get(1).rank());
        assertEquals(3, result.get(2).rank());
    }

    @Test
    void leaderboard_shouldClampLimitToMinimumOne() {
        when(predictions.leaderboard("demo", 1)).thenReturn(List.of());

        service.leaderboard("demo", 0);

        verify(predictions).leaderboard("demo", 1);
    }

    @Test
    void leaderboard_shouldClampLimitToMaximumTwoHundred() {
        when(predictions.leaderboard("demo", 200)).thenReturn(List.of());

        service.leaderboard("demo", 500);

        verify(predictions).leaderboard("demo", 200);
    }

    // -------------------- scoreOver --------------------

    @Test
    void scoreOver_shouldReturnNullWhenAlreadyScored() {
        when(overResults
                .existsByMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        "demo", 1, 1, 0))
                .thenReturn(true);

        OverResult result = service.scoreOver("demo", 1, 1, 0);

        assertNull(result);
        verify(inningsRepo, never())
                .findByMatchIdAndCycleNumberAndInningsNumber(anyString(), anyInt(), anyInt());
    }

    @Test
    void scoreOver_shouldReturnNullWhenInningsDoesNotExist() {
        when(overResults
                .existsByMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        "demo", 1, 1, 0))
                .thenReturn(false);

        when(inningsRepo.findByMatchIdAndCycleNumberAndInningsNumber(
                "demo", 1, 1))
                .thenReturn(Optional.empty());

        assertNull(service.scoreOver("demo", 1, 1, 0));
    }

    @Test
    void scoreOver_shouldSaveResultAndScorePendingPredictions() {
        MatchInnings in = innings(1, 1, InningsStatus.LIVE, 20);

        when(overResults
                .existsByMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        "demo", 1, 1, 0))
                .thenReturn(false);

        when(inningsRepo.findByMatchIdAndCycleNumberAndInningsNumber(
                "demo", 1, 1))
                .thenReturn(Optional.of(in));

        when(balls.sumRunsInOver(10L, 0))
                .thenReturn(8L);

        Prediction p = savedPrediction();

        when(predictions
                .findByMatchIdAndCycleNumberAndInningsNumberAndOverNumberAndStatus(
                        "demo", 1, 1, 0, PredictionStatus.PENDING))
                .thenReturn(List.of(p));

        OverResult result = service.scoreOver("demo", 1, 1, 0);

        assertNotNull(result);
        assertEquals("demo", result.getMatchId());
        assertEquals(1, result.getCycleNumber());
        assertEquals(1, result.getInningsNumber());
        assertEquals(0, result.getOverNumber());
        assertEquals(8, result.getActualRuns());
        assertEquals(ScoreboardMath.bucketFor(8), result.getActualBucket());

        verify(overResults).save(any(OverResult.class));

        assertEquals(PredictionStatus.SCORED, p.getStatus());
        assertEquals(
                ScoreboardMath.predictionPoints("0-5", ScoreboardMath.bucketFor(8)),
                p.getPoints()
        );
        assertNotNull(p.getScoredAt());
    }

    @Test
    void scoreOver_shouldHandleNoPendingPredictions() {
        MatchInnings in = innings(1, 1, InningsStatus.LIVE, 20);

        when(overResults
                .existsByMatchIdAndCycleNumberAndInningsNumberAndOverNumber(
                        "demo", 1, 1, 0))
                .thenReturn(false);

        when(inningsRepo.findByMatchIdAndCycleNumberAndInningsNumber(
                "demo", 1, 1))
                .thenReturn(Optional.of(in));

        when(balls.sumRunsInOver(10L, 0))
                .thenReturn(0L);

        when(predictions
                .findByMatchIdAndCycleNumberAndInningsNumberAndOverNumberAndStatus(
                        "demo", 1, 1, 0, PredictionStatus.PENDING))
                .thenReturn(List.of());

        OverResult result = service.scoreOver("demo", 1, 1, 0);

        assertNotNull(result);
        assertEquals(0, result.getActualRuns());
        verify(overResults).save(any(OverResult.class));
    }
}
