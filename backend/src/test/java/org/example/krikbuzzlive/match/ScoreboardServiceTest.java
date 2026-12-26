
package org.example.krikbuzzlive.match;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScoreboardServiceTest {

    @Mock
    private MatchRepository matchRepo;

    @Mock
    private MatchInningsRepository inningsRepo;

    @Mock
    private MatchSequenceRepository sequenceRepo;

    @InjectMocks
    private ScoreboardService scoreboardService;

    private Match match;

    @BeforeEach
    void setUp() {
        match = new Match();
        match.setId("demo");
        match.setTeamOne("India");
        match.setTeamTwo("Australia");
        match.setStatus(MatchStatus.LIVE);
    }

    @Test
    void current_shouldThrowNotFoundWhenMatchDoesNotExist() {
        when(matchRepo.findById("unknown")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> scoreboardService.current("unknown")
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(matchRepo).findById("unknown");
        verifyNoInteractions(sequenceRepo, inningsRepo);
    }

    @Test
    void current_shouldReturnDefaultScoreboardWhenNoInningsStarted() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(sequenceRepo.findById("demo")).thenReturn(Optional.empty());
        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.empty());

        Scoreboard result = scoreboardService.current("demo");

        assertEquals("demo", result.matchId());
        assertEquals("India", result.teamOne());
        assertEquals("Australia", result.teamTwo());
        assertEquals(0, result.cycleNumber());
        assertEquals(0, result.inningsNumber());
        assertEquals(0, result.runs());
        assertEquals(0, result.wickets());
        assertEquals("0.0", result.overs());
        assertEquals("NOT_STARTED", result.status());
        assertNull(result.result());
        assertEquals(0L, result.lastSeq());
    }

    @Test
    void current_shouldReturnLastSequenceFromMatchSequence() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));

        MatchSequence sequence = mock(MatchSequence.class);
        when(sequence.getLastSeq()).thenReturn(105L);

        when(sequenceRepo.findById("demo")).thenReturn(Optional.of(sequence));
        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.empty());

        Scoreboard result = scoreboardService.current("demo");

        assertEquals(105L, result.lastSeq());
    }

    @Test
    void current_shouldReturnFirstInningsScoreboard() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(sequenceRepo.findById("demo")).thenReturn(Optional.empty());

        MatchInnings innings = createInnings(
                1, 1, "India", "Australia",
                120, 2, 90, 20,
                null, InningsStatus.LIVE
        );

        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(innings));

        Scoreboard result = scoreboardService.current("demo");

        assertEquals(1, result.cycleNumber());
        assertEquals(1, result.inningsNumber());
        assertEquals("India", result.battingTeam());
        assertEquals("Australia", result.bowlingTeam());
        assertEquals(120, result.runs());
        assertEquals(2, result.wickets());
        assertEquals(90, result.legalBalls());
        assertEquals("15.0", result.overs());
        assertEquals(20, result.maxOvers());
        assertEquals("LIVE", result.status());
        assertNull(result.result());
    }

    @Test
    void current_shouldUseDefaultMaxOversWhenNull() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(sequenceRepo.findById("demo")).thenReturn(Optional.empty());

        MatchInnings innings = createInnings(
                1, 1, "India", "Australia",
                50, 1, 30, null,
                null, InningsStatus.LIVE
        );

        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(innings));

        Scoreboard result = scoreboardService.current("demo");

        assertEquals(20, result.maxOvers());
    }

    @Test
    void current_shouldCalculateRequiredRateForLiveSecondInnings() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(sequenceRepo.findById("demo")).thenReturn(Optional.empty());

        MatchInnings innings = createInnings(
                1, 2, "Australia", "India",
                80, 2, 60, 20,
                150, InningsStatus.LIVE
        );

        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(innings));

        Scoreboard result = scoreboardService.current("demo");

        assertEquals(2, result.inningsNumber());
        assertEquals(150, result.target());
        assertNotNull(result.requiredRate());
        assertTrue(result.requiredRate() > 0);
        assertEquals("LIVE", result.status());
    }

    @Test
    void current_shouldNotCalculateRequiredRateWhenInningsIsCompleted() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(sequenceRepo.findById("demo")).thenReturn(Optional.empty());

        MatchInnings innings = createInnings(
                1, 2, "Australia", "India",
                151, 5, 100, 20,
                150, InningsStatus.COMPLETED
        );

        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(innings));

        MatchInnings firstInnings = createInnings(
                1, 1, "India", "Australia",
                150, 8, 120, 20,
                null, InningsStatus.COMPLETED
        );

        when(inningsRepo.findByMatchIdAndCycleNumberAndInningsNumber(
                "demo", 1, 1
        )).thenReturn(Optional.of(firstInnings));

        Scoreboard result = scoreboardService.current("demo");

        assertNull(result.requiredRate());
        assertEquals("Australia won by 5 wickets", result.result());
    }

    @Test
    void current_shouldReturnRunsResultWhenFirstTeamWins() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(sequenceRepo.findById("demo")).thenReturn(Optional.empty());

        MatchInnings secondInnings = createInnings(
                1, 2, "Australia", "India",
                120, 10, 120, 20,
                151, InningsStatus.COMPLETED
        );

        MatchInnings firstInnings = createInnings(
                1, 1, "India", "Australia",
                150, 10, 120, 20,
                null, InningsStatus.COMPLETED
        );

        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(secondInnings));

        when(inningsRepo.findByMatchIdAndCycleNumberAndInningsNumber(
                "demo", 1, 1
        )).thenReturn(Optional.of(firstInnings));

        Scoreboard result = scoreboardService.current("demo");

        assertEquals("India won by 30 runs", result.result());
    }

    @Test
    void current_shouldReturnMatchTiedWhenScoresAreEqual() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(sequenceRepo.findById("demo")).thenReturn(Optional.empty());

        MatchInnings secondInnings = createInnings(
                1, 2, "Australia", "India",
                150, 10, 120, 20,
                151, InningsStatus.COMPLETED
        );

        MatchInnings firstInnings = createInnings(
                1, 1, "India", "Australia",
                150, 10, 120, 20,
                null, InningsStatus.COMPLETED
        );

        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(secondInnings));

        when(inningsRepo.findByMatchIdAndCycleNumberAndInningsNumber(
                "demo", 1, 1
        )).thenReturn(Optional.of(firstInnings));

        Scoreboard result = scoreboardService.current("demo");

        assertEquals("Match tied", result.result());
    }

    @Test
    void current_shouldReturnNullResultWhenFirstInningsRecordIsMissing() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(sequenceRepo.findById("demo")).thenReturn(Optional.empty());

        MatchInnings secondInnings = createInnings(
                1, 2, "Australia", "India",
                120, 8, 110, 20,
                151, InningsStatus.COMPLETED
        );

        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(secondInnings));

        when(inningsRepo.findByMatchIdAndCycleNumberAndInningsNumber(
                "demo", 1, 1
        )).thenReturn(Optional.empty());

        Scoreboard result = scoreboardService.current("demo");

        assertNull(result.result());
    }

    @Test
    void current_shouldNotCalculateResultForFirstInnings() {
        when(matchRepo.findById("demo")).thenReturn(Optional.of(match));
        when(sequenceRepo.findById("demo")).thenReturn(Optional.empty());

        MatchInnings innings = createInnings(
                1, 1, "India", "Australia",
                150, 5, 100, 20,
                null, InningsStatus.COMPLETED
        );

        when(inningsRepo.findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(innings));

        Scoreboard result = scoreboardService.current("demo");

        assertNull(result.result());

        verify(inningsRepo, never())
                .findByMatchIdAndCycleNumberAndInningsNumber(anyString(), anyInt(), anyInt());
    }

    private MatchInnings createInnings(
            int cycle,
            int inningsNumber,
            String battingTeam,
            String bowlingTeam,
            int runs,
            int wickets,
            int legalBalls,
            Integer maxOvers,
            Integer target,
            InningsStatus status
    ) {
        MatchInnings innings = new MatchInnings();
        innings.setId((long) inningsNumber);
        innings.setMatchId("demo");
        innings.setCycleNumber(cycle);
        innings.setInningsNumber(inningsNumber);
        innings.setBattingTeam(battingTeam);
        innings.setBowlingTeam(bowlingTeam);
        innings.setTotalRuns(runs);
        innings.setWickets(wickets);
        innings.setLegalBalls(legalBalls);
        innings.setMaxOvers(maxOvers);
        innings.setTargetRuns(target);
        innings.setStatus(status);

        return innings;
    }
}
