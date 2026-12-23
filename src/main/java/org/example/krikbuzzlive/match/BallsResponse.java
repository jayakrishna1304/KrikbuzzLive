package org.example.krikbuzzlive.match;

import java.util.List;

/** The contract: { "balls": [...] } */
public record BallsResponse(List<BallDto> balls) {

}
