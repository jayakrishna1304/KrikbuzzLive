
package org.example.krikbuzzlive.match;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BallQueryServiceTest {

    @Mock
    private BallRepository ballRepo;

    @Mock
    private MatchInningsRepository inningsRepo;

    @Mock
    private MatchRepository matchRepo;

    @InjectMocks
    private BallQueryService ballQueryService;

    private Ball ball;
    private MatchInnings innings;

    @BeforeEach
    void setUp() {
        ball = new Ball();
        ball.setId(1L);
        ball.setMatchId("demo");
        ball.setInningsId(10L);
        ball.setSeq(105L);
        ball.setOverNumber(4);
        ball.setBallNumber(3);
        ball.setStrikerId(101L);
        ball.setNonStrikerId(102L);
        ball.setBowlerId(201L);
        ball.setStrikerName("Virat Kohli");
        ball.setBowlerName("Pat Cummins");
        ball.setBatsmanRuns(4);
        ball.setExtras(0);
        ball.setTotalRuns(4);
        ball.setExtraType(ExtraType.NONE);
        ball.setLegalDelivery(true);
        ball.setWicket(false);
        ball.setCreatedAt(Instant.parse("2026-12-25T10:00:00Z"));

        innings = new MatchInnings();
        innings.setId(10L);
        innings.setMatchId("demo");
        innings.setCycleNumber(1);
        innings.setInningsNumber(1);
        innings.setBattingTeam("India");
        innings.setBowlingTeam("Australia");
    }

    @Test
    void since_shouldReturnBallDtos() {
        when(matchRepo.existsById("demo")).thenReturn(true);
        when(ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc("demo", 100L))
                .thenReturn(List.of(ball));
        when(inningsRepo.findAllById(List.of(10L)))
                .thenReturn(List.of(innings));

        List<BallDto> result = ballQueryService.since("demo", 100L, null);

        assertEquals(1, result.size());

        BallDto dto = result.get(0);
        assertEquals("ball", dto.type());
        assertEquals("demo", dto.matchId());
        assertEquals(105L, dto.seq());
        assertEquals(1, dto.cycleNumber());
        assertEquals(1, dto.innings());
        assertEquals(4, dto.over());
        assertEquals(3, dto.ball());
        assertEquals("Virat Kohli", dto.striker());
        assertEquals("Pat Cummins", dto.bowler());
        assertEquals(4, dto.totalRuns());
        assertEquals("NONE", dto.extraType());
        assertTrue(dto.legal());
        assertFalse(dto.wicket());

        verify(matchRepo).existsById("demo");
        verify(ballRepo)
                .findByMatchIdAndSeqGreaterThanOrderBySeqAsc("demo", 100L);
        verify(inningsRepo).findAllById(List.of(10L));
    }

    @Test
    void since_shouldThrowNotFoundWhenMatchDoesNotExist() {
        when(matchRepo.existsById("unknown")).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> ballQueryService.since("unknown", 0L, null)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(matchRepo).existsById("unknown");
        verifyNoInteractions(ballRepo, inningsRepo);
    }

    @Test
    void since_shouldConvertNegativeSequenceToZero() {
        when(matchRepo.existsById("demo")).thenReturn(true);
        when(ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc("demo", 0L))
                .thenReturn(List.of());

        List<BallDto> result = ballQueryService.since("demo", -10L, null);

        assertTrue(result.isEmpty());

        verify(ballRepo)
                .findByMatchIdAndSeqGreaterThanOrderBySeqAsc("demo", 0L);
        verify(inningsRepo).findAllById(List.of());
    }

    @Test
    void since_shouldUseRequestedLimit() {
        when(matchRepo.existsById("demo")).thenReturn(true);
        when(ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                eq("demo"), eq(100L), any(Pageable.class)
        )).thenReturn(List.of());

        List<BallDto> result = ballQueryService.since("demo", 100L, 5);

        assertTrue(result.isEmpty());

        verify(ballRepo).findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                eq("demo"),
                eq(100L),
                argThat(pageable ->
                        pageable.getPageNumber() == 0 &&
                                pageable.getPageSize() == 5
                )
        );
    }

    @Test
    void since_shouldClampLimitToMinimumOne() {
        when(matchRepo.existsById("demo")).thenReturn(true);
        when(ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                eq("demo"), eq(100L), any(Pageable.class)
        )).thenReturn(List.of());

        ballQueryService.since("demo", 100L, 0);

        verify(ballRepo).findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                eq("demo"),
                eq(100L),
                argThat(pageable -> pageable.getPageSize() == 1)
        );
    }

    @Test
    void since_shouldClampLimitToMaximum10000() {
        when(matchRepo.existsById("demo")).thenReturn(true);
        when(ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                eq("demo"), eq(100L), any(Pageable.class)
        )).thenReturn(List.of());

        ballQueryService.since("demo", 100L, 20000);

        verify(ballRepo).findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                eq("demo"),
                eq(100L),
                argThat(pageable -> pageable.getPageSize() == 10000)
        );
    }

    @Test
    void since_shouldThrowWhenInningsAreMissing() {
        when(matchRepo.existsById("demo")).thenReturn(true);
        when(ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc("demo", 100L))
                .thenReturn(List.of(ball));
        when(inningsRepo.findAllById(List.of(10L)))
                .thenReturn(List.of());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> ballQueryService.since("demo", 100L, null)
        );

        assertTrue(exception.getMessage().contains("Innings not found for ball ID: 1"));
    }
}
