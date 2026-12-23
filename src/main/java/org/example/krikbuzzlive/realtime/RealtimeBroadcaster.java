package org.example.krikbuzzlive.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.krikbuzzlive.match.BallRecordedEvent;
import org.example.krikbuzzlive.match.InningsCompletedEvent;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * The link between the simulator and the fans. The simulator publishes an event after each
 * database commit; this class pushes it to the WebSocket hub. Runs first (Order 1), before scoring.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RealtimeBroadcaster {

    private final BallHub hub;

    @Order(1)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBall(BallRecordedEvent e) {
        try {
            hub.broadcastBall(e.ball());
        } catch (Exception ex) {
            log.error("Broadcast of ball {} failed", e.ball().seq(), ex);
        }
    }

    @Order(2)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onInningsEnd(InningsCompletedEvent e) {
        try {
            hub.broadcast(e.matchId(), new InningsEndMessage("innings_end", e.matchId(),
                    e.inningsNumber(), e.runs(), e.wickets(), e.reason()));
        } catch (Exception ex) {
            log.error("Broadcast of innings end failed", ex);
        }
    }
}
