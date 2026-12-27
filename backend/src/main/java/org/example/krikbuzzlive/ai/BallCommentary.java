
package org.example.krikbuzzlive.ai;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "ball_commentaries")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BallCommentary {

    @Id
    private String id;

    private String matchId;
    private long ballSeq;

    private int cycleNumber;
    private int innings;
    private int over;
    private int ball;

    private long strikerId;
    private String striker;
    private long bowlerId;
    private String bowler;

    private int batsmanRuns;
    private int extras;
    private int totalRuns;
    private String extraType;

    private boolean legal;
    private boolean wicket;
    private String wicketType;
    private Long playerOutId;

    private String commentary;

    private String provider;
    private String model;

    private String status;
    private int attempts;
    private String errorMessage;

    private Instant createdAt;
    private Instant updatedAt;
}
