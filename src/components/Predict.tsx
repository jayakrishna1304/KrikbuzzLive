import { useEffect, useState } from 'react';
import { api } from '../lib/api';
import { EP } from '../config';
import { useApp } from '../app-context';
import { legal, total } from '../lib/score';
import type { Ball } from '../types';
const B = ['0-5', '6-10', '11+'];
export default function Predict({ id, balls, visible }: { id: string; balls: Ball[]; visible: boolean }) {
  const { user, toast } = useApp();
  const key = `picks:${user.id ?? user.email}:${id}`;
  const [picks, setPicks] = useState(() => JSON.parse(localStorage.getItem(key) || '{}'));
  const [result, setResult] = useState<{ o: number; runs: number; pts: number } | null>(null);
  const last = balls.at(-1), innings = last?.innings ?? 1, over = (last?.over ?? 0) + 1;
  const save = (p: Record<string, string>) => { setPicks(p); localStorage.setItem(key, JSON.stringify(p)); };
  useEffect(() => {
    for (const [k, bucket] of Object.entries<string>(picks)) {
      const [n, o] = k.split('.').map(Number);
      const set = balls.filter(b => b.innings === n && b.over === o);
      if (set.filter(legal).length < 6) continue;
      const runs = set.reduce((a, b) => a + total(b), 0);
      const gap = Math.abs(B.indexOf(bucket) - (runs <= 5 ? 0 : runs <= 10 ? 1 : 2));
      const pts = gap === 0 ? 10 : gap === 1 ? 3 : 0;
      setResult({ o, runs, pts });
      const h = JSON.parse(localStorage.getItem(`history:${user.id ?? user.email}`) || '[]');
      localStorage.setItem(`history:${user.id ?? user.email}`, JSON.stringify([{ o, bucket, runs, pts }, ...h].slice(0, 20)));
      const { [k]: _, ...rest } = picks; save(rest);
      setTimeout(() => setResult(null), 4000);
      break;
    }
  }, [balls, picks]);
  const pick = (bucket: string) => api(EP.predictions(id), { innings, over, bucket })
    .then(() => { save({ ...picks, [`${innings}.${over}`]: bucket }); toast(`Locked in ${bucket} for over ${over}`, 'ok'); })
    .catch(e => toast(e.message));
  const chosen = picks[`${innings}.${over}`];
  return <>
    {visible && <div className="panel"><h3>Runs in over {over}?</h3>
      <div className="row">{B.map(b => <button key={b} className={chosen === b ? '' : 'ghost'} disabled={!!chosen} onClick={() => pick(b)}>{b}</button>)}</div></div>}
    {result && <div className={`result ${result.pts ? 'win' : 'lose'}`} role="status">
      <strong>{result.pts === 10 ? '🎉 Correct!' : result.pts ? '👏 Close!' : '❌ Missed'}</strong>
      <span>Over {result.o}: {result.runs} runs, +{result.pts} points</span></div>}
  </>;
}
