import { useState } from 'react';
import { useMatches, isLive } from '../lib/useMatches';
import { useVoice } from '../lib/useVoice';
import { useParams, useLocation } from 'react-router-dom';
import { useMatchSocket } from '../lib/useMatchSocket';
import { summary, card, total } from '../lib/score';
import Predict from '../components/Predict';
import { Chat, Leaderboard, Ask } from '../components/Social';
import type { MatchInfo } from '../types';
// only live matches open the score, chat and voice screens
export default function MatchRoute() {
  const { id } = useParams(), state = useLocation().state;
  const { list, error } = useMatches();
  const meta = list?.find(m => String(m.id) === id) ?? (state as MatchInfo);
  if (meta && isLive(meta)) return <Match key={id} id={id} meta={meta} />;
  if (error) return <p role="alert">{error}</p>;
  if (!list) return <p>Loading match</p>;
  return <p>{meta ? 'This match is not live yet. Come back when it starts.' : 'Match not found.'}</p>;
}
function Match({ id, meta }: { id: string; meta: MatchInfo }) {
  const { balls, chat, status, summary: recap } = useMatchSocket(id);
  const voice = useVoice(balls);
  const [tab, setTab] = useState('Live');
  const teams = [meta.teamA ?? 'Team A', meta.teamB ?? 'Team B'];
  const last = balls.at(-1), innings = last?.innings ?? 1;
  const now = summary(balls.filter(b => b.innings === innings));
  const i = teams.indexOf(tab) + 1, mine = balls.filter(b => b.innings === i), c = card(mine);
  return <>
    <section className="score" aria-live="polite">
      <span className="live">{status}</span><h2>{teams[innings - 1]}</h2>
      <strong key={last?.seq}>{now.runs}/{now.wickets}</strong>
      <p>{now.overs} overs, run rate {now.rr}</p>
    </section>
    <div className="tabs" role="tablist">{['Live', ...teams, 'Predict', 'Chat', 'Leaders', 'Ask'].map(t =>
      <button key={t} role="tab" aria-selected={tab === t} onClick={() => setTab(t)}>{t}</button>)}</div>
    {recap && <div className="panel"><h3>Innings {recap.innings} summary</h3><p>{recap.text}</p><ul>{recap.highlights?.map(h => <li key={h}>{h}</li>)}</ul></div>}
    {tab === 'Live' && (balls.length ? <ul>{balls.slice(-30).reverse().map(b => <li key={b.seq}>
      <b className={b.wicket ? 'chip out' : 'chip'}>{b.wicket ? 'W' : total(b)}</b>
      <span>{b.over}.{b.ball} {b.commentary ?? `${b.bowler} to ${b.batter}`}</span></li>)}</ul> : <p>Waiting for the first ball</p>)}
    {i > 0 && (mine.length ? <div className="panel">
      <table><thead><tr><th>Batter</th><th>R</th><th>B</th></tr></thead><tbody>{c.bat.map(([n, p]) => <tr key={n}><td>{n}{p.out ? '' : ' *'}</td><td>{p.r}</td><td>{p.b}</td></tr>)}</tbody></table>
      <table><thead><tr><th>Bowler</th><th>R</th><th>W</th></tr></thead><tbody>{c.bowl.map(([n, p]) => <tr key={n}><td>{n}</td><td>{p.r}</td><td>{p.w}</td></tr>)}</tbody></table>
    </div> : <p>This team has not batted yet</p>)}
    {/* stays mounted so results animate on any tab */}
    <Predict id={id} balls={balls} visible={tab === 'Predict'} />
    {tab === 'Chat' && <Chat id={id} messages={chat} />}
    {tab === 'Leaders' && <Leaderboard id={id} over={last?.over} />}
    {tab === 'Ask' && <Ask id={id} />}
    <div className="player">
      <div><b>{voice.on ? 'Now playing' : 'AI commentary'}</b><p>{balls.findLast(b => b.commentary)?.commentary ?? 'Waiting for commentary'}</p></div>
      {voice.on && <span className="eq" aria-hidden="true"><i /><i /><i /></span>}
      <button className="round" aria-label={voice.on ? 'Stop voice commentary' : 'Play voice commentary'} onClick={voice.toggle}>{voice.on ? '⏸' : '▶'}</button>
    </div>
  </>;
}
