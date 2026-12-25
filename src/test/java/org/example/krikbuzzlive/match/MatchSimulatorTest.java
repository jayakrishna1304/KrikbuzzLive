
package org.example.krikbuzzlive.match;

import org.example.krikbuzzlive.match.engine.Delivery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchSimulatorTest {

    @Mock
    private MatchRepository matchRepo;

    @Mock
    private MatchPlayerRepository matchPlayerRepo;

    @Mock
    private PlayerRepository playerRepo;

    @Mock
    private MatchInningsRepository inningsRepo;

    @Mock
    private BallRepository ballRepo;

    @Mock
    private BallRecorder recorder;

    @InjectMocks
    private MatchSimulator simulator;

    private Match match;
    private List<MatchPlayer> squad;
    private List<Player> players;

    @BeforeEach
    void setUp() {
        match = new Match();
        match.setId("demo");
        match.setTeamOne("India");
        match.setTeamTwo("Australia");
        match.setFormat(MatchFormat.T20);

        squad = List.of(
                createMatchPlayer(1L, "India", "Batter", 1),
                createMatchPlayer(2L, "India", "All-rounder", 2),
                createMatchPlayer(3L, "India", "Bowler", 3),
                createMatchPlayer(4L, "Australia", "Batter", 1),
                createMatchPlayer(5L, "Australia", "All-rounder", 2),
                createMatchPlayer(6L, "Australia", "Bowler", 3)
        );

        players = List.of(
                createPlayer(1L, "Virat Kohli"),
                createPlayer(2L, "Rohit Sharma"),
                createPlayer(3L, "Jasprit Bumrah"),
                createPlayer(4L, "Steve Smith"),
                createPlayer(5L, "David Warner"),
                createPlayer(6L, "Pat Cummins")
        );
    }

    @Test
    void advance_shouldThrowWhenMatchDoesNotExist() {
        when(matchRepo.findById("unknown"))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> simulator.advance("unknown")
        );

        assertEquals("Unknown match unknown", exception.getMessage());
        verifyNoInteractions(
                matchPlayerRepo, playerRepo, inningsRepo, ballRepo, recorder
        );
    }

    @Test
    void advance_shouldRejectTestMatch() {
        match.setFormat(MatchFormat.TEST);

        when(matchRepo.findById("demo"))
                .thenReturn(Optional.of(match));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> simulator.advance("demo")
        );

        assertEquals(
                "TEST matches are not supported by the simulator",
                exception.getMessage()
        );

        verifyNoInteractions(
                matchPlayerRepo, playerRepo, inningsRepo, ballRepo, recorder
        );
    }

    @Test
    void advance_shouldRejectInsufficientPlayers() {
        when(matchRepo.findById("demo"))
                .thenReturn(Optional.of(match));

        when(matchPlayerRepo.findByMatchIdOrderByBattingOrderAsc("demo"))
                .thenReturn(List.of(
                        squad.get(0),
                        squad.get(3)
                ));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> simulator.advance("demo")
        );

        assertTrue(exception.getMessage().contains(
                "needs players in match_players for both teams"
        ));

        verifyNoInteractions(playerRepo, inningsRepo, ballRepo, recorder);
    }

    @Test
    void advance_shouldStartFirstInningsAndRecordBall() {
        prepareMatch();

        MatchInnings created = createInnings(
                10L, 1, 1, "India", "Australia", null
        );

        when(inningsRepo
                .findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.empty());

        when(recorder.startInnings(
                "demo", 1, 1, "India", "Australia", 20, null
        )).thenReturn(created);

        BallDto expected = mock(BallDto.class);

        when(recorder.record(
                eq("demo"),
                eq(10L),
                eq(1),
                any(Delivery.class),
                anyString(),
                anyString()
        )).thenReturn(expected);

        BallDto actual = simulator.advance("demo");

        assertSame(expected, actual);

        verify(recorder).startInnings(
                "demo", 1, 1, "India", "Australia", 20, null
        );

        verify(recorder).record(
                eq("demo"),
                eq(10L),
                eq(1),
                any(Delivery.class),
                anyString(),
                anyString()
        );
    }

    @Test
    void advance_shouldUse50OversForOdi() {
        match.setFormat(MatchFormat.ODI);
        prepareMatch();

        MatchInnings created = createInnings(
                10L, 1, 1, "India", "Australia", null
        );

        when(inningsRepo
                .findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.empty());

        when(recorder.startInnings(
                "demo", 1, 1, "India", "Australia", 50, null
        )).thenReturn(created);

        when(recorder.record(
                eq("demo"),
                eq(10L),
                eq(1),
                any(Delivery.class),
                anyString(),
                anyString()
        )).thenReturn(mock(BallDto.class));

        simulator.advance("demo");

        verify(recorder).startInnings(
                "demo", 1, 1, "India", "Australia", 50, null
        );
    }

    @Test
    void advance_shouldReuseRuntimeForSubsequentBalls() {
        prepareMatch();

        MatchInnings created = createInnings(
                10L, 1, 1, "India", "Australia", null
        );

        when(inningsRepo
                .findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.empty());

        when(recorder.startInnings(
                "demo", 1, 1, "India", "Australia", 20, null
        )).thenReturn(created);

        when(recorder.record(
                eq("demo"),
                eq(10L),
                eq(1),
                any(Delivery.class),
                anyString(),
                anyString()
        )).thenReturn(mock(BallDto.class));

        simulator.advance("demo");
        simulator.advance("demo");

        verify(matchRepo, times(1)).findById("demo");
        verify(matchPlayerRepo, times(1))
                .findByMatchIdOrderByBattingOrderAsc("demo");

        verify(recorder, times(2)).record(
                eq("demo"),
                eq(10L),
                eq(1),
                any(Delivery.class),
                anyString(),
                anyString()
        );

        verify(recorder, times(1)).startInnings(
                "demo", 1, 1, "India", "Australia", 20, null
        );
    }

    @Test
    void advance_shouldStartSecondInningsWithTargetFromFirstInnings() {
        prepareMatch();

        MatchInnings firstInnings = createInnings(
                10L, 1, 1, "India", "Australia", null
        );
        firstInnings.setTotalRuns(175);
        firstInnings.setStatus(InningsStatus.COMPLETED);

        MatchInnings secondInnings = createInnings(
                11L, 1, 2, "Australia", "India", 176
        );

        when(inningsRepo
                .findTopByMatchIdOrderByCycleNumberDescInningsNumberDesc("demo"))
                .thenReturn(Optional.of(firstInnings));

        when(inningsRepo.findByMatchIdAndCycleNumberAndInningsNumber(
                "demo", 1, 1
        )).thenReturn(Optional.of(firstInnings));

        when(recorder.startInnings(
                "demo", 1, 2, "Australia", "India", 20, 176
        )).thenReturn(secondInnings);

        when(recorder.record(
                eq("demo"),
                eq(11L),
                eq(2),
                any(Delivery.class),
                anyString(),
                anyString()
        )).thenReturn(mock(BallDto.class));

        simulator.advance("demo");

        verify(recorder).startInnings(
                "demo", 1, 2, "Australia", "India", 20, 176
        );
    }

    @Test
    void tick_shouldNotAdvanceWhenDisabled() {
        ReflectionTestUtils.setField(simulator, "enabled", false);

        simulator.tick();

        verifyNoInteractions(
                matchRepo, matchPlayerRepo, playerRepo,
                inningsRepo, ballRepo, recorder
        );
    }

    private void prepareMatch() {
        when(matchRepo.findById("demo"))
                .thenReturn(Optional.of(match));

        when(matchPlayerRepo.findByMatchIdOrderByBattingOrderAsc("demo"))
                .thenReturn(squad);

        when(playerRepo.findAllById(anyList()))
                .thenReturn(players);
    }

    private MatchInnings createInnings(
            Long id,
            int cycle,
            int number,
            String batting,
            String bowling,
            Integer target
    ) {
        MatchInnings innings = new MatchInnings();
        innings.setId(id);
        innings.setMatchId("demo");
        innings.setCycleNumber(cycle);
        innings.setInningsNumber(number);
        innings.setBattingTeam(batting);
        innings.setBowlingTeam(bowling);
        innings.setMaxOvers(20);
        innings.setTargetRuns(target);
        innings.setStatus(InningsStatus.LIVE);

        return innings;
    }

    private MatchPlayer createMatchPlayer(
            Long playerId,
            String team,
            String role,
            int order
    ) {
        MatchPlayer player = new MatchPlayer();
        player.setPlayerId(playerId);
        player.setTeamName(team);
        player.setPlayingRole(role);
        player.setBattingOrder(order);
        return player;
    }

    private Player createPlayer(Long id, String name) {
        Player player = new Player();
        player.setId(id);
        player.setPlayerName(name);
        return player;
    }
}
