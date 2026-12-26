import { Link } from 'react-router-dom';
import { useMatches, isLive } from '../lib/useMatches';
import { useMatchSocket } from '../lib/useMatchSocket';
import { summary } from '../lib/score';
import { useApp } from '../app-context';
import type { MatchInfo } from '../types';
function LiveCard({ m }: { m: MatchInfo }) {
  const { balls } = useMatchSocket(m.id);
  const s = summary(balls.filter(b => b.innings === balls.at(-1)?.innings));
  return <Link className="panel hero" to={`/match/${m.id}`} state={m}>
    <span className="badge">● Live</span><h2>{m.teamA ?? 'Team A'} vs {m.teamB ?? 'Team B'}</h2>
    <strong>{s.runs}/{s.wickets}</strong><p>{s.overs} overs</p>
    <span className="play" aria-hidden="true">▶</span></Link>;
}
export default function Matches() {
  const { user } = useApp(), { list, error } = useMatches();
  if (error) return <p role="alert">{error}. Refresh to try again.</p>;
  if (!list) return <p>Loading matches</p>;
  const live = list.filter(isLive), next = list.filter(m => !isLive(m) && m.status?.toLowerCase() === 'upcoming');
  return <>
    <h1>Good to see you, {user.name}</h1>
    <h3>Live now</h3>{live.length ? <div className="grid">{live.map(m => <LiveCard key={m.id} m={m} />)}</div> : <p>No match is live right now.</p>}
    <h3>Upcoming</h3>{next.length ? next.map(m => <div key={m.id} className="panel match">
      <b>{m.teamA} vs {m.teamB}</b><span>{m.startTime ? new Date(m.startTime).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' }) : 'Time to be announced'}</span></div>) : <p>No upcoming matches yet.</p>}
    <h3>How to play</h3><p className="panel">Guess the next over’s runs before it starts. The right range earns 10 points and the next one earns 3.</p>
  </>;
}
