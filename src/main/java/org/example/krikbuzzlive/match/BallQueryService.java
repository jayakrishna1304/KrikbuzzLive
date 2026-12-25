
package org.example.krikbuzzlive.match;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.example.krikbuzzlive.realtime.BallHub;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Reads balls. The WebSocket reconnect (next step) will call exactly this same method.
 */
@Service
@RequiredArgsConstructor
public class BallQueryService {

    private final BallRepository ballRepo;
    private final MatchInningsRepository inningsRepo;
    private final MatchRepository matchRepo;

    @Transactional(readOnly = true)
    public List<BallDto> since(String matchId, long since, Integer limit) {

        if (!matchRepo.existsById(matchId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }

        long from = Math.max(since, 0);

        List<Ball> rows = (limit == null)
                ? ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                matchId, from
        )
                : ballRepo.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                matchId,
                from,
                PageRequest.of(0, Math.min(Math.max(limit, 1), 10_000))
        );

        return toDtos(rows);
    }

    private List<BallDto> toDtos(List<Ball> rows) {

        Map<Long, MatchInnings> inningsMap = inningsRepo
                .findAllById(
                        rows.stream()
                                .map(Ball::getInningsId)
                                .distinct()
                                .toList()
                )
                .stream()
                .collect(Collectors.toMap(
                        MatchInnings::getId,
                        innings -> innings
                ));

        return rows.stream()
                .map(ball -> {
                    MatchInnings innings = inningsMap.get(ball.getInningsId());

                    if (innings == null) {
                        throw new IllegalStateException(
                                "Innings not found for ball ID: " + ball.getId()
                        );
                    }

                    return BallDto.from(
                            ball,
                            innings.getCycleNumber(),
                            innings.getInningsNumber()
                    );
                })
                .toList();
    }

//    public int getviewerspermatch(String matchId){
//        return ball.getViewersPerMatch(matchId);
//    }
}
