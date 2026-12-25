import { useEffect, useState } from 'react';
import { api } from '../lib/api';
import { EP } from '../config';
import { useApp } from '../app-context';
import type { ChatMsg, Row } from '../types';
export function Chat({ id, messages }: { id: string; messages: ChatMsg[] }) {
  const { toast } = useApp();
  const [text, setText] = useState(''), [shake, setShake] = useState(false);
  const send = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!text.trim()) return;
    try { await api(EP.chat(id), { text }); setText(''); }
    catch (err) {
      setShake(true);
      toast(err.status === 422 ? 'Message blocked by moderation. Keep it respectful.' : err.status === 429 ? 'Too fast. 5 messages per 10 seconds.' : err.message);
    }
  };
  return <div className="panel">
    <div className="msgs" aria-live="polite">{messages.length ? messages.map((m, i) => <p key={m.id ?? i}><b>{m.name ?? m.user?.name}</b> {m.text}</p>) : <p>Say something about the match</p>}</div>
    <form className={`row ${shake ? 'shake' : ''}`} onAnimationEnd={() => setShake(false)} onSubmit={send}>
      <input aria-label="Message" value={text} maxLength={200} onChange={e => setText(e.target.value)} /><button>Send</button></form>
  </div>;
}
export function Leaderboard({ id, over }: { id: string; over?: number }) {
  const [rows, set] = useState<Row[]>(), [error, setError] = useState('');
  useEffect(() => { api(EP.leaderboard(id)).then(d => { set(d.leaderboard ?? d); setError(''); }).catch(e => setError(e.message)); }, [id, over]);
  if (error) return <p role="alert">{error}</p>;
  if (!rows) return <p>Loading leaderboard</p>;
  return rows.length ? <ol className="panel">{rows.map((r, i) => <li key={i}><span>{i + 1}. {r.name}</span><b>{r.points}</b></li>)}</ol> : <p>No points yet. Make a prediction.</p>;
}
export function Ask({ id }: { id: string }) {
  const [q, setQ] = useState(''), [a, setA] = useState('');
  const run = (question: string) => { setA('Checking the match data'); api(EP.ask(id), { question }).then(d => setA(d.answer)).catch(x => setA(x.message)); };
  const ask = (e: React.FormEvent) => { e.preventDefault(); run(q); };
  const SR = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
  const listen = () => {
    const r = new SR(); r.lang = 'en-IN';
    r.onresult = (e: any) => { const text = e.results[0][0].transcript; setQ(text); run(text); };
    r.onerror = () => setA('Could not hear you. Allow the microphone or type instead.');
    r.start();
  };
  return <div className="panel"><form className="row" onSubmit={ask}><input aria-label="Question" placeholder="Who is the top scorer?" value={q} onChange={e => setQ(e.target.value)} required /><button>Ask</button>{SR && <button type="button" className="ghost" aria-label="Ask by voice" onClick={listen}>🎤</button>}</form><p aria-live="polite">{a}</p></div>;
}
