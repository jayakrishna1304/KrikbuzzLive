
export type User = {
  id?: string | number;
  name: string;
  email: string;
  role: 'fan' | 'admin';
};

export type MatchInfo = {
  id: string;

  teamOne?: string;
  teamTwo?: string;

  teamA?: string;
  teamB?: string;

  battingTeam?: string;
  bowlingTeam?: string;

  status?: string;
  startTime?: string;
  venue?: string;
  format?: string;

  innings?: number;
  maxOvers?: number;
};

export type Ball = {
  type?: string;
  matchId?: string;

  seq: number;

  innings: number;
  over: number;
  ball: number;

  batsmanRuns?: number;
  totalRuns?: number;
  runs?: number;
  extras?: number;
  extraType?: string;

  legal?: boolean;
  wicket?: boolean;
  wicketType?: string;

  batter?: string;
  striker?: string;
  nonStriker?: string;

  bowler: string;

  strikerId?: number;
  bowlerId?: number;
  playerOut?: string;
  playerOutId?: number;

  commentary?: string;

  commentaryStatus?:
    | 'PENDING'
    | 'COMPLETED'
    | 'FAILED';
};

export type ChatMsg = {
  id?: string | number;

  name?: string;

  user?: {
    id?: string | number;
    name?: string;
  };

  text: string;

  createdAt?: string;
};

export type Recap = {
  innings: number;
  text: string;
  highlights?: string[];
};

export type Row = {
  name: string;
  points: number;
  userId?: number;
  rank?: number;
};

export type BatterScore = {
  r: number;
  b: number;
  fours: number;
  sixes: number;
  sr: number;
  out: boolean;
};

export type BowlerScore = {
  r: number;
  w: number;
  legalBalls: number;
  overs: string;
  maidens: number;
  economy: number;
};

export type PredictionBucket = '0-5' | '6-10' | '11+';

export type PredictionStatus = 'PENDING' | 'SCORED';

export type PredictionResult = {
  id: number;
  matchId: string;
  cycleNumber: number;
  innings: number;
  over: number;
  bucket: PredictionBucket;
  status: PredictionStatus;
  points: number;
  createdAt: string;
};

export type NextPrediction = {
  matchId: string;
  cycleNumber: number;
  innings: number;
  over: number;
  open: boolean;
  buckets: PredictionBucket[];
  myBucket: PredictionBucket | null;
};
