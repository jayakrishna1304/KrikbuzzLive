package org.example.krikbuzzlive.match;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "match_sequence")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MatchSequence {
    @Id
    private String matchId;
    private long lastSeq;
}
