package org.example.krikbuzzlive.match;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
public class Match {
    @Id
    private String id;                 // 'demo'
    private String teamOne;
    private String teamTwo;
    @Enumerated(EnumType.STRING)
    private MatchFormat format;
    @Enumerated(EnumType.STRING)
    private MatchStatus status;
    private String venue;
    private Instant startTime;
}
