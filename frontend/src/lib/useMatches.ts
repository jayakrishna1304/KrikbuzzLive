import { useEffect, useState } from 'react';
import { api } from './api';
import { EP, DEMO } from '../config';
import type { MatchInfo } from '../types';
export const isLive = (m: MatchInfo) => String(m.id) === DEMO || m.status?.toLowerCase() === 'live';
export function useMatches() {
  const [s, set] = useState<{ list: MatchInfo[] | null; error: string }>({ list: null, error: '' });
  useEffect(() => { api(EP.matches).then(d => set({ list: d.matches ?? d, error: '' })).catch(e => set({ list: null, error: e.message })); }, []);
  return s;
}
