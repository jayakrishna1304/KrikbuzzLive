
package org.example.krikbuzzlive.match;

import lombok.RequiredArgsConstructor;
import org.example.krikbuzzlive.match.engine.Delivery;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The ONLY class that writes balls and innings.
 * Each method is one database transaction.
 */
@Service
@RequiredArgsConstructor
public class BallRecorder {

    private final MatchSequenceRepository sequences;
    private final MatchInningsRepository inningsRepo;
    private final BallRepository ballRepo;
    private final ApplicationEventPublisher events;

    @Transactional
    public MatchInnings startInnings(
            String matchId,
            int cycleNumber,
            int number,
            String batting,
            String bowling,
            int maxOvers,
            Integer target
    ) {
        MatchInnings in = new MatchInnings();

        in.setMatchId(matchId);
        in.setCycleNumber(cycleNumber);
        in.setInningsNumber(number);
        in.setBattingTeam(batting);
        in.setBowlingTeam(bowling);
        in.setMaxOvers(maxOvers);
        in.setTargetRuns(target);
        in.setStatus(InningsStatus.LIVE);

        return inningsRepo.save(in);
    }

    /**
     * seq + ball + innings counters all commit together, or not at all.
     */
    @Transactional
    public BallDto record(
            String matchId,
            long inningsId,
            int inningsNumber,
            Delivery d,
            String strikerName,
            String bowlerName
    ) {
        MatchSequence seq = sequences.lockById(matchId)
                .orElseGet(() -> sequences.save(new MatchSequence(matchId, 0)));

        long next = seq.getLastSeq() + 1;
        seq.setLastSeq(next);

        MatchInnings in = inningsRepo.findById(inningsId).orElseThrow();

        in.setTotalRuns(in.getTotalRuns() + d.totalRuns());

        if (d.wicket()) {
            in.setWickets(in.getWickets() + 1);
        }

        if (d.legal()) {
            in.setLegalBalls(in.getLegalBalls() + 1);
        }

        Ball b = new Ball();

        b.setMatchId(matchId);
        b.setInningsId(inningsId);
        b.setSeq(next);
        b.setOverNumber(d.overNumber());
        b.setBallNumber(d.ballNumber());
        b.setStrikerId(d.strikerId());
        b.setNonStrikerId(d.nonStrikerId());
        b.setBowlerId(d.bowlerId());
        b.setStrikerName(strikerName);
        b.setBowlerName(bowlerName);
        b.setBatsmanRuns(d.batsmanRuns());
        b.setExtras(d.extras());
        b.setTotalRuns(d.totalRuns());
        b.setExtraType(d.extraType());
        b.setLegalDelivery(d.legal());
        b.setWicket(d.wicket());
        b.setWicketType(d.wicketType());
        b.setPlayerOutId(d.playerOutId());

        ballRepo.save(b);

        BallDto dto = BallDto.from(b, in.getCycleNumber(), inningsNumber);

        boolean overDone = d.legal() && in.getLegalBalls() % 6 == 0;

        events.publishEvent(new BallRecordedEvent(dto, overDone));

        return dto;
    }

    /**
     * Safe to call twice.
     */
    @Transactional
    public void completeInnings(long inningsId, EndReason reason) {

        MatchInnings in = inningsRepo.findById(inningsId).orElseThrow();

        if (in.getStatus() == InningsStatus.COMPLETED) {
            return;
        }

        in.setStatus(InningsStatus.COMPLETED);
        in.setEndReason(reason);

        events.publishEvent(
                new InningsCompletedEvent(
                        in.getMatchId(),
                        in.getInningsNumber(),
                        in.getTotalRuns(),
                        in.getWickets(),
                        reason
                )
        );
    }
}
