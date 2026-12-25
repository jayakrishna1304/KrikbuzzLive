
package org.example.krikbuzzlive.prediction;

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
@Table(name = "predictions")
@Getter
@Setter
@NoArgsConstructor
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    private String matchId;

    private int cycleNumber;

    private int inningsNumber;

    private int overNumber;

    private String bucket; // "0-5", "6-10", "11+"

    private int points;

    @Enumerated(EnumType.STRING)
    private PredictionStatus status = PredictionStatus.PENDING;

    @CreationTimestamp
    private Instant createdAt;

    private Instant scoredAt;
}
