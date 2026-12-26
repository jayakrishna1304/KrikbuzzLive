import { useEffect, useState } from 'react';
import { WS } from '../config';
import type { Ball, ChatMsg, Recap } from '../types';
type State = { balls: Ball[]; chat: ChatMsg[]; status: string; summary?: Recap };
export function useMatchSocket(matchId: string) {
  const [s, set] = useState<State>({ balls: [], chat: [], status: 'connecting' });
  useEffect(() => {
    let ws, timer, last = 0, tries = 0, closed = false;
    set({ balls: [], chat: [], status: 'connecting' });
    const connect = () => {
      // handshake: matchId + last seq, so the server replays missed balls first
      ws = new WebSocket(`${WS}?matchId=${matchId}&since=${last}`);
      ws.onopen = () => { tries = 0; set(p => ({ ...p, status: 'live' })); };
      ws.onmessage = e => {
        let m; try { m = JSON.parse(e.data); } catch { return; }
        if (m.type === 'ball') {
          if (m.seq <= last) return;
          last = m.seq;
          // a lower innings number means the demo match restarted
          set(p => ({ ...p, balls: m.innings < p.balls.at(-1)?.innings ? [m] : [...p.balls, m] }));
        } else if (m.type === 'commentary') {
          set(p => ({ ...p, balls: p.balls.map(b => b.seq === m.seq ? { ...b, commentary: m.text } : b) }));
        } else if (m.type === 'summary') set(p => ({ ...p, summary: m }));
        else if (m.type === 'chat') set(p => ({ ...p, chat: [...p.chat.slice(-99), m] }));
      };
      ws.onclose = () => {
        if (closed) return;
        set(p => ({ ...p, status: 'reconnecting' }));
        timer = setTimeout(connect, Math.min(1000 * 2 ** tries++, 10000));
      };
    };
    connect();
    return () => { closed = true; clearTimeout(timer); ws.close(); };
  }, [matchId]);
  return s;
}
