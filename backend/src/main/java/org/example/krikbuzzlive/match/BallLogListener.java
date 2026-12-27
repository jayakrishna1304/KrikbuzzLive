
package org.example.krikbuzzlive.match;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class BallLogListener {

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onBall(BallRecordedEvent event) {

        BallDto ball = event.ball();

        log.info(
                "[{}] seq={} inn={} {}.{} {} to {} -> {} run(s){}{}",
                ball.matchId(),
                ball.seq(),
                ball.innings(),
                ball.over(),
                ball.ball(),
                ball.bowler(),
                ball.striker(),
                ball.totalRuns(),
                ball.wicket()
                        ? " WICKET (" + ball.wicketType() + ")"
                        : "",
                ball.legal()
                        ? ""
                        : " [" + ball.extraType() + "]"
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onInnings(InningsCompletedEvent event) {

        log.info(
                "[{}] innings {} finished: {}/{} ({})",
                event.matchId(),
                event.inningsNumber(),
                event.runs(),
                event.wickets(),
                event.reason()
        );
    }
}
