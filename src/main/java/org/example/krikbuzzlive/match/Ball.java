package org.example.krikbuzzlive.match;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "balls")
@Getter
@Setter
@NoArgsConstructor
public class Ball {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String matchId;
    private Long inningsId;
    private long seq;                   // the replay key: only ever goes up
    private int overNumber;             // 0-based
    private int ballNumber;             // 1..6
    private long strikerId;
    private long nonStrikerId;
    private long bowlerId;
    private String strikerName;         // snapshot copies, so commentary / Ask never need another lookup
    private String bowlerName;
    private int batsmanRuns;
    private int extras;
    private int totalRuns;
    @Enumerated(EnumType.STRING)
    private ExtraType extraType = ExtraType.NONE;
    private boolean legalDelivery = true;
    private boolean wicket;
    private String wicketType;
    private Long playerOutId;
    @CreationTimestamp
    private Instant createdAt;
}
