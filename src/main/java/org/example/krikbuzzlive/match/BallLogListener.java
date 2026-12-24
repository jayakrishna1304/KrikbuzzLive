package org.example.krikbuzzlive.match;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Day-1 listener: just prints each ball so you can SEE the simulator working. */
@Slf4j
@Component
public class BallLogListener {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBall(BallRecordedEvent e) {
        BallDto b = e.ball();
        log.info("[{}] seq={} inn={} {}.{} {} to {} -> {} run(s){}{}",
                b.matchId(), b.seq(), b.innings(), b.over(), b.ball(), b.bowler(), b.striker(),
                b.totalRuns(), b.wicket() ? " WICKET (" + b.wicketType() + ")" : "",
                b.legal() ? "" : " [" + b.extraType() + "]");
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onInnings(InningsCompletedEvent e) {
        log.info("[{}] innings {} finished: {}/{} ({})", e.matchId(), e.inningsNumber(), e.runs(), e.wickets(), e.reason());
    }
}
