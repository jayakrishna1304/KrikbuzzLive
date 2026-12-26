package org.example.krikbuzzlive.match;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "match_innings",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_match_cycle_innings",
                        columnNames = {"match_id", "cycle_number", "innings_number"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class MatchInnings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String matchId;

    private int cycleNumber;
    private int inningsNumber; // Always 1 or 2 within a cycle

    private String battingTeam;
    private String bowlingTeam;

    private Integer maxOvers;
    private int totalRuns;
    private int wickets;
    private int legalBalls;

    private Integer targetRuns;

    @Enumerated(EnumType.STRING)
    private InningsStatus status = InningsStatus.NOT_STARTED;

    @Enumerated(EnumType.STRING)
    private EndReason endReason;
}