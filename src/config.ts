export const API = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';
export const WS = import.meta.env.VITE_WS_URL ?? 'ws://localhost:8080/ws';
export const DEMO = import.meta.env.VITE_DEMO_MATCH_ID ?? 'demo';
export const EP = {
  signup: '/api/auth/signup', login: '/api/auth/login', matches: '/api/matches',
  predictions: id => `/api/matches/${id}/predictions`,
  leaderboard: id => `/api/matches/${id}/leaderboard`,
  chat: id => `/api/matches/${id}/chat`,
  ask: id => `/api/matches/${id}/ask`,
  simulate: id => `/api/matches/${id}/simulate`,
};
