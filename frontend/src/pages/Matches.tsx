
import { Link } from 'react-router-dom';

import { useMatches, isLive } from '../lib/useMatches';
import { useApp } from '../app-context';
import type { MatchInfo } from '../types';

function LiveCard({ m }: { m: MatchInfo }) {
  return (
    <Link
      className="match-card live-card"
      to={`/match/${m.id}`}
      state={m}
    >
      <div className="card-top">
        <span className="live-pill">
          <i /> LIVE
        </span>

        <span className="muted">
          Live match centre
        </span>
      </div>

      <div className="teams">
        <div>
          <span className="team-mark">A</span>
          <b>{m.teamA ?? m.teamOne ?? 'Team A'}</b>
        </div>
      </div>

      <div className="teams second-team">
        <span className="team-mark alt">B</span>
        <b>{m.teamB ?? m.teamTwo ?? 'Team B'}</b>
        <span className="muted">Match centre ↗</span>
      </div>

      <div className="card-bottom">
        <span>LIVE MATCH · {m.id}</span>
        <span>OPEN MATCH →</span>
      </div>
    </Link>
  );
}

function UpcomingFixture({ match }: { match: MatchInfo }) {
  return (
    <article className="fixture">
      <b>
        {match.teamA ?? match.teamOne ?? 'Team A'}
        {' '}
        <span className="muted">vs</span>
        {' '}
        {match.teamB ?? match.teamTwo ?? 'Team B'}
      </b>

      <span className="muted">
        {match.startTime
          ? new Date(match.startTime).toLocaleString('en-IN', {
              dateStyle: 'medium',
              timeStyle: 'short',
            })
          : 'Schedule to be announced'}
      </span>
    </article>
  );
}

export default function Matches() {
  const { user } = useApp();

  const {
    list,
    error,
    loading,
    refresh,
  } = useMatches();

  if (loading && !list) {
    return (
      <div className="loading-panel" role="status">
        Loading match centre…
      </div>
    );
  }

  if (error && !list) {
    return (
      <div className="panel">
        <h2>Couldn't load matches</h2>

        <p role="alert">{error}</p>

        <button onClick={() => void refresh()}>
          Try again
        </button>
      </div>
    );
  }

  const matches = list ?? [];

  const live = matches.filter(isLive);

  const next = matches.filter(
    match =>
      !isLive(match) &&
      match.status?.toLowerCase() === 'upcoming'
  );

  return (
    <div className="home-page">
      <section className="welcome">
        <div>
          <div className="eyebrow">
            YOUR DAILY CRICKET FIX
          </div>

          <h1>
            Welcome back, {user?.name?.split(' ')[0] || 'Fan'}.
          </h1>

          <p className="muted">
            Every ball. Every moment. Live.
          </p>
        </div>

        <span className="welcome-ball">🏏</span>
      </section>

      <div className="section-heading">
        <div>
          <div className="eyebrow">HAPPENING NOW</div>
          <h2>Live matches</h2>
        </div>

        <span className="muted">
          {live.length} LIVE
        </span>
      </div>

      {live.length > 0 ? (
        <div className="match-grid">
          {live.map(match => (
            <LiveCard
              key={match.id}
              m={match}
            />
          ))}
        </div>
      ) : (
        <div className="empty-state">
          No live matches at the moment. Check back soon.
        </div>
      )}

      <div className="section-heading">
        <div>
          <div className="eyebrow">UP NEXT</div>
          <h2>Upcoming fixtures</h2>
        </div>
      </div>

      {next.length > 0 ? (
        <div className="fixture-list">
          {next.map(match => (
            <UpcomingFixture
              key={match.id}
              match={match}
            />
          ))}
        </div>
      ) : (
        <div className="empty-state">
          Fixtures will appear here when scheduled.
        </div>
      )}

      <section className="how-panel">
        <div className="eyebrow">PLAY ALONG</div>

        <h2>Make every over count.</h2>

        <p>
          Predict the runs in the next over. Score 10 points
          for the right bucket or 3 for the neighboring
          bucket. Your predictions update the leaderboard.
        </p>
      </section>

      {error && list && (
        <p className="muted" role="status">
          Couldn't refresh matches. Showing the last
          successfully loaded data.
        </p>
      )}
    </div>
  );
}
