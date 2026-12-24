import { useEffect, useRef, useState } from 'react';
import type { Ball } from '../types';
export function useVoice(balls: Ball[]) {
  const [on, setOn] = useState(false), spoken = useRef(0);
  const latest = balls.findLast(b => b.commentary);
  useEffect(() => {
    if (!on || !latest || latest.seq <= spoken.current) return;
    spoken.current = latest.seq;
    speechSynthesis.cancel(); // stay in step with the live ball
    const u = new SpeechSynthesisUtterance(latest.commentary);
    u.lang = 'en-IN'; speechSynthesis.speak(u);
  }, [on, latest?.seq]);
  useEffect(() => () => speechSynthesis.cancel(), []);
  const toggle = () => {
    if (on) speechSynthesis.cancel();
    else { spoken.current = latest?.seq ?? 0; speechSynthesis.speak(new SpeechSynthesisUtterance('Voice commentary on')); }
    setOn(!on);
  };
  return { on, toggle };
}
