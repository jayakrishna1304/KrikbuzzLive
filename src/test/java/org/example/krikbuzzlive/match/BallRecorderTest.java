
package org.example.krikbuzzlive.match;

import org.example.krikbuzzlive.match.engine.Delivery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BallRecorderTest {

    @Mock
    private MatchSequenceRepository sequences;

    @Mock
    private MatchInningsRepository inningsRepo;

    @Mock
    private BallRepository ballRepo;

    @Mock
    private ApplicationEventPublisher events;

    @InjectMocks
    private BallRecorder recorder;

    private MatchInnings innings;

    @BeforeEach
    void setUp() {
        innings = new MatchInnings();
        innings.setId(10L);
        innings.setMatchId("demo");
        innings.setCycleNumber(1);
        innings.setInningsNumber(1);
        innings.setBattingTeam("India");
        innings.setBowlingTeam("Australia");
        innings.setMaxOvers(20);
        innings.setTotalRuns(0);
        innings.setWickets(0);
        innings.setLegalBalls(0);
        innings.setStatus(InningsStatus.LIVE);
    }

    @Test
    void startInnings_shouldCreateAndSaveInnings() {

        when(inningsRepo.save(any(MatchInnings.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MatchInnings result = recorder.startInnings(
                "demo", 1, 1, "India", "Australia", 20, null
        );

        assertNotNull(result);
        assertEquals("demo", result.getMatchId());
        assertEquals(1, result.getCycleNumber());
        assertEquals(1, result.getInningsNumber());
        assertEquals("India", result.getBattingTeam());
        assertEquals("Australia", result.getBowlingTeam());
        assertEquals(20, result.getMaxOvers());
        assertNull(result.getTargetRuns());
        assertEquals(InningsStatus.LIVE, result.getStatus());

        verify(inningsRepo).save(any(MatchInnings.class));
    }

    @Test
    void startInnings_shouldSaveTargetForSecondInnings() {

        when(inningsRepo.save(any(MatchInnings.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MatchInnings result = recorder.startInnings(
                "demo", 1, 2, "Australia", "India", 20, 176
        );

        assertEquals(1, result.getCycleNumber());
        assertEquals(2, result.getInningsNumber());
        assertEquals(176, result.getTargetRuns());
    }

    @Test
    void record_shouldCreateBallAndUpdateInningsCounters() {

        MatchSequence sequence = new MatchSequence("demo", 5);

        when(sequences.lockById("demo"))
                .thenReturn(Optional.of(sequence));

        when(inningsRepo.findById(10L))
                .thenReturn(Optional.of(innings));

        Delivery delivery = new Delivery(
                0, 1, 1L, 2L, 6L,
                4, 0,
                ExtraType.NONE,
                true, false, null, null
        );

        BallDto result = recorder.record(
                "demo", 10L, 1,
                delivery, "Virat Kohli", "Pat Cummins"
        );

        assertNotNull(result);
        assertEquals(6L, sequence.getLastSeq());
        assertEquals(4, innings.getTotalRuns());
        assertEquals(0, innings.getWickets());
        assertEquals(1, innings.getLegalBalls());

        ArgumentCaptor<Ball> ballCaptor =
                ArgumentCaptor.forClass(Ball.class);

        verify(ballRepo).save(ballCaptor.capture());

        Ball savedBall = ballCaptor.getValue();

        assertEquals("demo", savedBall.getMatchId());
        assertEquals(10L, savedBall.getInningsId());
        assertEquals(6L, savedBall.getSeq());
        assertEquals(1L, savedBall.getStrikerId());
        assertEquals(2L, savedBall.getNonStrikerId());
        assertEquals(6L, savedBall.getBowlerId());
        assertEquals("Virat Kohli", savedBall.getStrikerName());
        assertEquals("Pat Cummins", savedBall.getBowlerName());
        assertEquals(4, savedBall.getBatsmanRuns());
        assertEquals(4, savedBall.getTotalRuns());
        assertEquals(ExtraType.NONE, savedBall.getExtraType());
        assertTrue(savedBall.isLegalDelivery());
        assertFalse(savedBall.isWicket());

        verify(events).publishEvent(any(BallRecordedEvent.class));
    }

    @Test
    void record_shouldCreateSequenceWhenItDoesNotExist() {

        when(sequences.lockById("demo"))
                .thenReturn(Optional.empty());

        when(sequences.save(any(MatchSequence.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(inningsRepo.findById(10L))
                .thenReturn(Optional.of(innings));

        Delivery delivery = new Delivery(
                0, 1, 1L, 2L, 6L,
                1, 0,
                ExtraType.NONE,
                true, false, null, null
        );

        recorder.record(
                "demo", 10L, 1,
                delivery, "Virat Kohli", "Pat Cummins"
        );

        ArgumentCaptor<MatchSequence> sequenceCaptor =
                ArgumentCaptor.forClass(MatchSequence.class);

        verify(sequences).save(sequenceCaptor.capture());

        assertEquals("demo", sequenceCaptor.getValue().getMatchId());
        assertEquals(1L, sequenceCaptor.getValue().getLastSeq());
    }

    @Test
    void record_shouldUpdateWicketCounter() {

        when(sequences.lockById("demo"))
                .thenReturn(Optional.of(new MatchSequence("demo", 0)));

        when(inningsRepo.findById(10L))
                .thenReturn(Optional.of(innings));

        Delivery delivery = new Delivery(
                0, 1, 1L, 2L, 6L,
                0, 0,
                ExtraType.NONE,
                true, true, "BOWLED", 1L
        );

        recorder.record(
                "demo", 10L, 1,
                delivery, "Virat Kohli", "Pat Cummins"
        );

        assertEquals(1, innings.getWickets());
        assertEquals(1, innings.getLegalBalls());

        verify(ballRepo).save(any(Ball.class));
    }

    @Test
    void record_shouldNotIncrementLegalBallsForIllegalDelivery() {

        when(sequences.lockById("demo"))
                .thenReturn(Optional.of(new MatchSequence("demo", 0)));

        when(inningsRepo.findById(10L))
                .thenReturn(Optional.of(innings));

        Delivery delivery = new Delivery(
                0, 1, 1L, 2L, 6L,
                0, 1,
                ExtraType.WIDE,
                false, false, null, null
        );

        recorder.record(
                "demo", 10L, 1,
                delivery, "Virat Kohli", "Pat Cummins"
        );

        assertEquals(1, innings.getTotalRuns());
        assertEquals(0, innings.getLegalBalls());
    }

    @Test
    void completeInnings_shouldMarkInningsCompleted() {

        when(inningsRepo.findById(10L))
                .thenReturn(Optional.of(innings));

        recorder.completeInnings(10L, null);

        assertEquals(InningsStatus.COMPLETED, innings.getStatus());

        verify(events).publishEvent(any(InningsCompletedEvent.class));
    }

    @Test
    void completeInnings_shouldNotPublishEventWhenAlreadyCompleted() {

        innings.setStatus(InningsStatus.COMPLETED);

        when(inningsRepo.findById(10L))
                .thenReturn(Optional.of(innings));

        recorder.completeInnings(10L, null);

        assertEquals(InningsStatus.COMPLETED, innings.getStatus());

        verify(events, never())
                .publishEvent(any(InningsCompletedEvent.class));
    }

    @Test
    void completeInnings_shouldThrowWhenInningsDoesNotExist() {

        when(inningsRepo.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                java.util.NoSuchElementException.class,
                () -> recorder.completeInnings(99L, null)
        );
    }
}
