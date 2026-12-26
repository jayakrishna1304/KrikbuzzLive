
package org.example.krikbuzzlive.match;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.krikbuzzlive.auth.JwtService;
import org.example.krikbuzzlive.auth.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MatchController.class)
@AutoConfigureMockMvc(addFilters = false)
class MatchControllerTest {

    @Autowired
    private MockMvc mockMvc;

//    @Autowired
//    private ObjectMapper objectMapper;

    // Controller dependencies

    @MockitoBean
    private MatchRepository matchRepo;

    @MockitoBean
    private BallQueryService ballQuery;

    @MockitoBean
    private ScoreboardService scoreboardService;

    @MockitoBean
    private MatchSimulator simulator;

    // Security filter dependencies

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;


    // 1. GET ALL MATCHES
    private final ObjectMapper objectMapper = new ObjectMapper();
    @Test
    void list_shouldReturnMatches() throws Exception {

        Match match = new Match();
        match.setId("demo");
        match.setTeamOne("India");
        match.setTeamTwo("Australia");
        match.setStatus(MatchStatus.UPCOMING);
        match.setStartTime(Instant.parse("2026-12-25T10:00:00Z"));

        when(matchRepo.findAll()).thenReturn(List.of(match));

        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("demo"))
                .andExpect(jsonPath("$[0].teamOne").value("India"))
                .andExpect(jsonPath("$[0].teamTwo").value("Australia"))
                .andExpect(jsonPath("$[0].status").value("UPCOMING"));

        verify(matchRepo).findAll();
    }


    // 2. GET BALLS AFTER A SEQUENCE NUMBER

    @Test
    void balls_shouldReturnBallsAfterGivenSequence() throws Exception {

        when(ballQuery.since("demo", 10L, 5))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/matches/demo/balls")
                        .param("since", "10")
                        .param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls").isArray())
                .andExpect(jsonPath("$.balls").isEmpty());

        verify(ballQuery).since("demo", 10L, 5);
    }


    // 3. GET CURRENT SCOREBOARD

    @Test
    void scoreboard_shouldReturnCurrentScoreboard() throws Exception {

        Scoreboard scoreboard = new Scoreboard(
                "demo",
                "India",
                "Australia",
                1,
                1,
                1,
                "India",
                "Australia",
                120,
                2,
                90,
                "15.0",
                8.0,
                null,
                null,
                20,
                "LIVE",
                null,
                105L
        );

        when(scoreboardService.current("demo")).thenReturn(scoreboard);

        mockMvc.perform(get("/api/matches/demo/scoreboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchId").value("demo"))
                .andExpect(jsonPath("$.runs").value(120))
                .andExpect(jsonPath("$.wickets").value(2))
                .andExpect(jsonPath("$.overs").value("15.0"))
                .andExpect(jsonPath("$.lastSeq").value(105));

        verify(scoreboardService).current("demo");
    }


    // 4. SIMULATE - MATCH NOT FOUND

    @Test
    void simulate_shouldReturnNotFoundWhenMatchDoesNotExist()
            throws Exception {

        when(matchRepo.existsById("unknown")).thenReturn(false);

        mockMvc.perform(post("/api/matches/unknown/simulate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SimulateRequest(3))))
                .andExpect(status().isNotFound());

        verify(matchRepo).existsById("unknown");
        verifyNoInteractions(simulator);
    }


    // 5. SIMULATE REQUESTED NUMBER OF BALLS

    @Test
    void simulate_shouldGenerateRequestedNumberOfBalls()
            throws Exception {

        when(matchRepo.existsById("demo")).thenReturn(true);

        BallDto ball = mock(BallDto.class);
        when(ball.seq()).thenReturn(105L);

        when(simulator.advance("demo")).thenReturn(ball);

        mockMvc.perform(post("/api/matches/demo/simulate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SimulateRequest(3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.generated").value(3))
                .andExpect(jsonPath("$.lastSeq").value(105));

        verify(simulator, times(3)).advance("demo");
    }


    // 6. SIMULATE - MAXIMUM 60 BALLS

    @Test
    void simulate_shouldLimitGeneratedBallsTo60()
            throws Exception {

        when(matchRepo.existsById("demo")).thenReturn(true);

        BallDto ball = mock(BallDto.class);
        when(ball.seq()).thenReturn(200L);

        when(simulator.advance("demo")).thenReturn(ball);

        mockMvc.perform(post("/api/matches/demo/simulate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SimulateRequest(100))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.generated").value(60));

        verify(simulator, times(60)).advance("demo");
    }
}
