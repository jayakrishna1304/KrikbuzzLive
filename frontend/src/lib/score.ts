
import type { Ball } from '../types';

const normalize = (value?: string): string =>
  (value ?? '')
    .toLowerCase()
    .replace(/[-_\s]/g, '');

export const legal = (ball: Ball): boolean => {
  const type = normalize(ball.extraType);

  return type !== 'wide' && type !== 'noball';
};

export const total = (ball: Ball): number =>
  ball.totalRuns ??
  ((ball.runs ?? ball.batsmanRuns ?? 0) + (ball.extras ?? 0));

export function summary(balls: Ball[]) {
  const runs = balls.reduce(
    (sum, ball) => sum + total(ball),
    0
  );

  const legalBalls = balls.filter(legal).length;
  const wickets = balls.filter(ball => ball.wicket).length;

  const overs =
    `${Math.floor(legalBalls / 6)}.${legalBalls % 6}`;

  const runRate = legalBalls
    ? (runs * 6) / legalBalls
    : 0;

  return {
    runs,
    wickets,
    legalBalls,
    overs,
    rr: runRate.toFixed(2),
  };
}

export interface BatterStats {
  r: number;
  b: number;
  fours: number;
  sixes: number;
  sr: number;
  out: boolean;
}

export interface BowlerStats {
  r: number;
  w: number;
  legalBalls: number;
  overs: string;
  maidens: number;
  economy: number;
}

export function card(balls: Ball[]) {
  const bat: Record<string, BatterStats> = {};
  const bowl: Record<string, BowlerStats> = {};

  // Track runs conceded in each bowler's individual over.
  const overRuns: Record<string, number> = {};
  const completedOvers = new Set<string>();

  balls.forEach(ball => {
    const batterName =
      ball.batter ?? ball.striker ?? 'Unknown batter';

    const bowlerName =
      ball.bowler ?? 'Unknown bowler';

    const batter = bat[batterName] ??= {
      r: 0,
      b: 0,
      fours: 0,
      sixes: 0,
      sr: 0,
      out: false,
    };

    const bowler = bowl[bowlerName] ??= {
      r: 0,
      w: 0,
      legalBalls: 0,
      overs: '0.0',
      maidens: 0,
      economy: 0,
    };

    const extraType = normalize(ball.extraType);
    const wicketType = normalize(ball.wicketType);

    const batsmanRuns =
      ball.runs ?? ball.batsmanRuns ?? 0;

    const deliveryTotal = total(ball);

    // Batter runs and boundaries.
    batter.r += batsmanRuns;

    if (batsmanRuns === 4) batter.fours++;
    if (batsmanRuns === 6) batter.sixes++;

    // A batter faces a ball unless it is a wide.
    if (extraType !== 'wide') {
      batter.b++;
    }

    // Batter dismissal.
    if (
      ball.wicket &&
      ![
        'runout',
        'retiredhurt',
        'obstructingthefield',
      ].includes(wicketType)
    ) {
      batter.out = true;
    }

    // Bowler runs conceded.
    if (
      !['bye', 'legbye'].includes(extraType)
    ) {
      bowler.r += deliveryTotal;
    }

    // Track runs conceded in this over.
    const overKey =
      `${bowlerName}-${ball.innings}-${ball.over}`;

    overRuns[overKey] =
      (overRuns[overKey] ?? 0) +
      (
        ['bye', 'legbye'].includes(extraType)
          ? 0
          : deliveryTotal
      );

    // Bowler legal deliveries.
    if (legal(ball)) {
      bowler.legalBalls++;
    }

    // Bowler wickets.
    if (
      ball.wicket &&
      ![
        'runout',
        'retiredhurt',
        'obstructingthefield',
      ].includes(wicketType)
    ) {
      bowler.w++;
    }

    // An over is complete after six legal deliveries.
    const overLegalBalls = balls.filter(
      item =>
        item.bowler === ball.bowler &&
        item.innings === ball.innings &&
        item.over === ball.over &&
        legal(item)
    ).length;

    if (overLegalBalls >= 6) {
      completedOvers.add(overKey);
    }
  });

  // Batting strike rates.
  Object.values(bat).forEach(player => {
    player.sr = player.b
      ? Number(((player.r / player.b) * 100).toFixed(2))
      : 0;
  });

  // Bowling figures and maiden overs.
  Object.entries(bowl).forEach(([name, player]) => {
    player.overs =
      `${Math.floor(player.legalBalls / 6)}.${player.legalBalls % 6}`;

    player.economy = player.legalBalls
      ? Number(
          ((player.r * 6) / player.legalBalls).toFixed(2)
        )
      : 0;

    player.maidens = [...completedOvers].filter(key => {
      const [bowlerName] = key.split('-');
      return bowlerName === name && (overRuns[key] ?? 0) === 0;
    }).length;
  });

  return {
    bat: Object.entries(bat),
    bowl: Object.entries(bowl),
  };
}
