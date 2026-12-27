
const trimTrailingSlash = (value: string) =>
  value.replace(/\/+$/, '');

export const API = trimTrailingSlash(
  import.meta.env.VITE_API_URL ??
  'https://krikbuzzlive-production-18570212.up.railway.app'
);

export const WS = trimTrailingSlash(
  import.meta.env.VITE_WS_URL ??
  'wss://krikbuzzlive-production-18570212.up.railway.app/ws'
);

export const WS_BASE = WS;

export const DEMO =
  import.meta.env.VITE_DEMO_MATCH_ID ?? 'demo';

export const EP = {
  health: '/api/health',

  signup: '/api/auth/signup',
  login: '/api/auth/login',

  matches: '/api/matches',

  scoreboard: (id: string) =>
    `/api/matches/${encodeURIComponent(id)}/scoreboard`,

  balls: (id: string, since = 0) =>
    `/api/matches/${encodeURIComponent(id)}/balls?since=${encodeURIComponent(String(since))}`,

  predictions: (id: string) =>
    `/api/matches/${encodeURIComponent(id)}/predictions`,

  leaderboard: (id: string) =>
    `/api/matches/${encodeURIComponent(id)}/predictions/leaderboard`,

  chat: (id: string) =>
    `/api/matches/${encodeURIComponent(id)}/chat`,

  ask: (id: string) =>
    `/api/matches/${encodeURIComponent(id)}/ask`,

  simulate: (id: string) =>
    `/api/matches/${encodeURIComponent(id)}/simulate`,

  commentaryPreference:
    '/api/ai-commentary/preference',
};

export function matchSocketUrl(
  matchId: string,
  since = 0,
  token?: string
) {
  const params = new URLSearchParams();

  params.set('matchId', matchId);
  params.set('since', String(since));

  if (token) {
    params.set('token', token);
  }

  return `${WS}?${params.toString()}`;
}
