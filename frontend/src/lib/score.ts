import type { Ball } from '../types';
export const legal = (b: Ball) => !['wide', 'noball'].includes(b.extraType);
export const total = (b: Ball) => (b.runs || 0) + (b.extras || 0);
export function summary(balls: Ball[]) {
  const runs = balls.reduce((a, b) => a + total(b), 0), n = balls.filter(legal).length;
  return { runs, wickets: balls.filter(b => b.wicket).length, overs: `${Math.floor(n / 6)}.${n % 6}`, rr: n ? (runs * 6 / n).toFixed(2) : '0.00' };
}
export function card(balls: Ball[]) {
  const bat: Record<string, { r: number; b: number; out?: boolean }> = {}, bowl: Record<string, { r: number; w: number }> = {};
  balls.forEach(b => {
    const p = bat[b.batter] ??= { r: 0, b: 0 }, q = bowl[b.bowler] ??= { r: 0, w: 0 };
    p.r += b.runs || 0; if (b.extraType !== 'wide') p.b++;
    if (!['bye', 'legbye'].includes(b.extraType)) q.r += total(b);
    if (b.wicket) { p.out = true; if (b.wicketType !== 'runout') q.w++; }
  });
  return { bat: Object.entries(bat), bowl: Object.entries(bowl) };
}
