package org.example.krikbuzzlive.match.engine;

import java.util.List;
import java.util.Random;
import org.example.krikbuzzlive.match.EndReason;
import org.example.krikbuzzlive.match.ExtraType;

/**
 * The state of ONE innings, and the rules of cricket that move it forward.
 *
 *   generate(random)  -> invents the next delivery (does NOT change the state)
 *   apply(delivery)   -> changes the state
 *
 * Because apply() is deterministic, we can rebuild the state after a restart by
 * replaying the saved balls from the database through apply().
 */
public class InningsState {

    // chance of each event on any delivery
    static final double P_WIDE = 0.040;
    static final double P_NO_BALL = 0.015;
    static final double P_BYE = 0.020;
    static final double BASE_P_WICKET = 0.050;

    private static final int[] RUN_VALUES = {0, 1, 2, 3, 4, 6};
    private static final double[] BASE_RUN_WEIGHTS = {38, 34, 9, 1, 10, 4};

    private final List<Long> battingOrder;   // player ids, in batting order
    private final List<Long> bowlers;        // player ids, rotated one per over
    private final int maxOvers;
    private final Integer target;            // null in the first innings

    private int nextBatter = 2;              // index in battingOrder of the next man in
    private long striker;
    private long nonStriker;
    private int runs;
    private int wickets;
    private int legalBalls;

    public InningsState(List<Long> battingOrder, List<Long> bowlers, int maxOvers, Integer target) {
        if (battingOrder.size() < 2) throw new IllegalArgumentException("Need at least 2 batters");
        if (bowlers.isEmpty()) throw new IllegalArgumentException("Need at least 1 bowler");
        this.battingOrder = List.copyOf(battingOrder);
        this.bowlers = List.copyOf(bowlers);
        this.maxOvers = maxOvers;
        this.target = target;
        this.striker = battingOrder.get(0);
        this.nonStriker = battingOrder.get(1);
    }

    public int runs() { return runs; }
    public int wickets() { return wickets; }
    public int legalBalls() { return legalBalls; }
    public long striker() { return striker; }
    public long nonStriker() { return nonStriker; }
    public Integer target() { return target; }
    public int maxOvers() { return maxOvers; }

    /** Why the innings is over, or null if it is still going. */
    public EndReason endReason() {
        if (target != null && runs >= target) return EndReason.CHASE_COMPLETED;
        if (wickets >= battingOrder.size() - 1) return EndReason.ALL_OUT;
        if (legalBalls >= maxOvers * 6) return EndReason.OVERS_COMPLETED;
        return null;
    }

    public boolean isFinished() {
        return endReason() != null;
    }

    // ------------------------------------------------------------------ generate

    public Delivery generate(Random rnd) {
        if (isFinished()) throw new IllegalStateException("Innings already finished");
        int over = legalBalls / 6;
        int ballNo = (legalBalls % 6) + 1;
        long bowler = bowlers.get(over % bowlers.size());

        double x = rnd.nextDouble();

        if (x < P_WIDE) {
            return make(over, ballNo, bowler, 0, 1, ExtraType.WIDE, false, false, null, null);
        }
        x -= P_WIDE;

        if (x < P_NO_BALL) {
            int bat = (int) pick(rnd, new double[]{0, 1, 4, 6}, new double[]{50, 25, 15, 10});
            return make(over, ballNo, bowler, bat, 1, ExtraType.NO_BALL, false, false, null, null);
        }
        x -= P_NO_BALL;

        if (x < P_BYE) {
            int extras = rnd.nextInt(5) == 0 ? 2 : 1;
            ExtraType type = rnd.nextBoolean() ? ExtraType.BYE : ExtraType.LEG_BYE;
            return make(over, ballNo, bowler, 0, extras, type, true, false, null, null);
        }
        x -= P_BYE;

        double boundary = 1.0, wicketMult = 1.0, dot = 1.0;
        double progress = (double) over / maxOvers;
        if (progress < 0.30) {                       // powerplay
            boundary = 1.15;
        } else if (progress >= 0.80) {               // death overs
            boundary = 1.4;
            wicketMult = 1.5;
            dot = 0.9;
        } else {                                     // middle overs
            boundary = 0.9;
        }
        double pressure = chasePressure();
        boundary *= pressure;
        if (pressure > 1.0) wicketMult *= pressure;

        if (x < BASE_P_WICKET * wicketMult) {
            String type = pickString(rnd,
                    new String[]{"bowled", "caught", "lbw", "run out", "stumped"},
                    new double[]{25, 45, 15, 8, 7});
            long out = striker;
            int bat = 0;
            if (type.equals("run out")) {
                bat = rnd.nextInt(3);
                out = rnd.nextBoolean() ? striker : nonStriker;
            }
            return make(over, ballNo, bowler, bat, 0, ExtraType.NONE, true, true, type, out);
        }

        double[] w = BASE_RUN_WEIGHTS.clone();
        w[0] *= dot;
        w[4] *= boundary;
        w[5] *= boundary;
        int bat = (int) pick(rnd, toDouble(RUN_VALUES), w);
        return make(over, ballNo, bowler, bat, 0, ExtraType.NONE, true, false, null, null);
    }

    private Delivery make(int over, int ballNo, long bowler, int bat, int extras, ExtraType type,
                          boolean legal, boolean wicket, String wicketType, Long out) {
        return new Delivery(over, ballNo, striker, nonStriker, bowler, bat, extras, type,
                legal, wicket, wicketType, out);
    }

    /** > 1 when a chasing side is behind the clock and must attack, < 1 when it is cruising. */
    private double chasePressure() {
        if (target == null) return 1.0;
        int ballsLeft = maxOvers * 6 - legalBalls;
        if (ballsLeft <= 0) return 1.0;
        double required = (target - runs) * 6.0 / ballsLeft;
        if (required > 12) return 1.5;
        if (required > 9) return 1.25;
        if (required < 6) return 0.8;
        return 1.0;
    }

    // --------------------------------------------------------------------- apply

    public void apply(Delivery d) {
        runs += d.totalRuns();
        if (d.legal()) legalBalls++;

        if (d.wicket()) {
            wickets++;
            boolean inningsContinues = wickets < battingOrder.size() - 1;
            if (inningsContinues && nextBatter < battingOrder.size()) {
                long incoming = battingOrder.get(nextBatter++);
                if (d.playerOutId() != null && d.playerOutId() == nonStriker) {
                    nonStriker = incoming;
                } else {
                    striker = incoming;
                }
            }
        } else {
            // runs the batters physically ran: bat runs, plus byes / leg byes. Wides and the no-ball penalty are not run.
            int running = d.batsmanRuns();
            if (d.extraType() == ExtraType.BYE || d.extraType() == ExtraType.LEG_BYE) running += d.extras();
            if (running % 2 == 1) swap();
        }

        if (d.legal() && legalBalls % 6 == 0) swap();   // end of over: batters change ends
    }

    private void swap() {
        long t = striker;
        striker = nonStriker;
        nonStriker = t;
    }

    // ------------------------------------------------------------------- helpers

    private static double[] toDouble(int[] a) {
        double[] r = new double[a.length];
        for (int i = 0; i < a.length; i++) r[i] = a[i];
        return r;
    }

    private static double pick(Random rnd, double[] values, double[] weights) {
        return values[pickIndex(rnd, weights)];
    }

    private static String pickString(Random rnd, String[] values, double[] weights) {
        return values[pickIndex(rnd, weights)];
    }

    private static int pickIndex(Random rnd, double[] weights) {
        double total = 0;
        for (double w : weights) total += w;
        double r = rnd.nextDouble() * total;
        for (int i = 0; i < weights.length; i++) {
            r -= weights[i];
            if (r < 0) return i;
        }
        return weights.length - 1;
    }
}
