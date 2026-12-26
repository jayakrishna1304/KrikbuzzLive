package org.example.krikbuzzlive.prediction;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

/** The answer key for one over. The unique key on this table is what makes scoring happen only once. */
@Entity
@Table(name = "over_results")
@Getter
@Setter
@NoArgsConstructor
public class OverResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String matchId;
    private int inningsNumber;
    private int cycleNumber;
    private int overNumber;
    private int actualRuns;
    private String actualBucket;
    @CreationTimestamp
    private Instant createdAt;
}
