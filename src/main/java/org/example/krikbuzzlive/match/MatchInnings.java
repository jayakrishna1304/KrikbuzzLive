package org.example.krikbuzzlive.match;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "match_innings")
@Getter
@Setter
@NoArgsConstructor
public class MatchInnings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String matchId;
    private int inningsNumber;          // keeps increasing: 1, 2, 3, 4 ... for the looping demo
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
