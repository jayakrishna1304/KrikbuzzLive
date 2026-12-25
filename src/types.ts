export type User = { id?: string; name: string; email: string; role: 'fan' | 'admin' };
export type MatchInfo = { id: string; teamA?: string; teamB?: string; status?: string; startTime?: string };
export type Ball = { seq: number; innings: number; over: number; ball: number; runs?: number; extras?: number; extraType?: string; wicket?: boolean; wicketType?: string; batter: string; bowler: string; commentary?: string };
export type ChatMsg = { id?: string; name?: string; user?: { name: string }; text: string };
export type Recap = { innings: number; text: string; highlights?: string[] };
export type Row = { name: string; points: number };
