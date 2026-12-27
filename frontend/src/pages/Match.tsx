
import { useEffect, useRef, useState } from 'react';
import { useMatches, isLive } from '../lib/useMatches';
import { useVoice } from '../lib/useVoice';
import { useParams, useLocation } from 'react-router-dom';
import { useMatchSocket } from '../lib/useMatchSocket';
import { summary, card, total } from '../lib/score';
import Predict from '../components/Predict';
import { Chat, Leaderboard, Ask } from '../components/Social';
import type { MatchInfo, Ball } from '../types';
import { api } from '../lib/api';
import { EP } from '../config';
import { useApp } from '../app-context';

type Scoreboard = {
  matchId: string;
  teamOne: string;
  teamTwo: string;
  cycleNumber: number;
  inningsNumber: number;
  battingTeam: string;
  bowlingTeam: string;
  runs: number;
  wickets: number;
  legalBalls: number;
  overs: string;
  runRate: number;
  target: number | null;
  requiredRate: number | null;
  maxOvers: number;
  status: string;
  result: string | null;
  lastSeq: number;
};

export default function MatchRoute() {
  const { id } = useParams();
  const state = useLocation().state;
  const { list, error } = useMatches();

  const meta =
    list?.find(m => String(m.id) === id) ??
    (state as MatchInfo | undefined);

  if (meta && isLive(meta)) {
    return <Match key={id} id={id!} meta={meta} />;
  }

  if (error) return <p role="alert">{error}</p>;
  if (!list) return <p className="loading-panel">Loading match centre...</p>;

  return (
    <div className="empty-state">
      {meta ? 'This fixture has not started yet.' : 'Match not found.'}
    </div>
  );
}

function Match({ id, meta }: { id: string; meta: MatchInfo }) {
  const { toast } = useApp();

  const [scoreboard, setScoreboard] = useState<Scoreboard | null>(null);
  const [scoreError, setScoreError] = useState('');

  const {
    balls,
    chat,
    status,
    summary: recap,
  } = useMatchSocket(id, scoreboard?.cycleNumber);

  const voice = useVoice(balls);

  const [tab, setTab] = useState('Live');
  const [commentaryEnabled, setCommentaryEnabled] = useState(false);
  const [prefLoaded, setPrefLoaded] = useState(false);
  const [prefBusy, setPrefBusy] = useState(false);
  const [winnerVisible, setWinnerVisible] = useState(false);

  // Commentary pagination.
  const [commentaryPage, setCommentaryPage] = useState(1);
  const COMMENTARY_PAGE_SIZE = 10;

  const totalCommentaryPages = Math.max(
    1,
    Math.ceil(balls.length / COMMENTARY_PAGE_SIZE)
  );

  const safeCommentaryPage = Math.min(
    commentaryPage,
    totalCommentaryPages
  );

  const commentaryItems = [...balls]
    .reverse()
    .slice(
      (safeCommentaryPage - 1) * COMMENTARY_PAGE_SIZE,
      safeCommentaryPage * COMMENTARY_PAGE_SIZE
    );

  // Track the cycle for which the winner card has already appeared.
  const shownWinnerCycle = useRef<number | null>(null);

  const teams = [
    scoreboard?.teamOne ?? meta.teamOne ?? meta.teamA ?? 'Team A',
    scoreboard?.teamTwo ?? meta.teamTwo ?? meta.teamB ?? 'Team B',
  ];

  const last = balls.at(-1);
  const currentInnings = scoreboard?.inningsNumber ?? last?.innings ?? 1;

  const firstInningsTeam = scoreboard
    ? (
        scoreboard.inningsNumber === 1
          ? scoreboard.battingTeam
          : scoreboard.bowlingTeam
      )
    : teams[0];

  const inningsForTeam = (team: string) => {
    if (team === firstInningsTeam) return 1;
    return 2;
  };

  const getTeamBalls = (team: string) =>
    balls.filter(b => b.innings === inningsForTeam(team));

  const currentBalls = balls.filter(b => b.innings === currentInnings);
  const currentSummary = summary(currentBalls);

  const latestCommentary = [...balls]
    .reverse()
    .find(b => b.commentary)?.commentary;

  // Fetch scoreboard.
  useEffect(() => {
    let active = true;
    let busy = false;

    const load = async () => {
      if (busy) return;
      busy = true;

      try {
        const data = await api<Scoreboard>(EP.scoreboard(id));

        if (active) {
          setScoreboard(data);
          setScoreError('');
        }
      } catch (e) {
        if (active) {
          setScoreError(
            e instanceof Error
              ? e.message
              : 'Unable to load scoreboard'
          );
        }
      } finally {
        busy = false;
      }
    };

    void load();

    const timer = setInterval(load, 2500);

    return () => {
      active = false;
      clearInterval(timer);
    };
  }, [id]);

  // Commentary preference.
  useEffect(() => {
    let active = true;

    api<{ enabled: boolean }>(EP.commentaryPreference)
      .then(data => {
        if (active) setCommentaryEnabled(!!data.enabled);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setPrefLoaded(true);
      });

    return () => {
      active = false;
    };
  }, []);

  const toggleCommentary = async () => {
    setPrefBusy(true);

    try {
      const data = await api<{ enabled: boolean }>(
        EP.commentaryPreference,
        { enabled: !commentaryEnabled },
        'PUT'
      );

      setCommentaryEnabled(!!data.enabled);

      toast(
        `AI commentary ${data.enabled ? 'enabled' : 'disabled'}`,
        'ok'
      );
    } catch (e) {
      toast(
        e instanceof Error
          ? e.message
          : 'Unable to update preference'
      );
    } finally {
      setPrefBusy(false);
    }
  };

  // Winner celebration: show once when the completed match has a result.
  useEffect(() => {
    if (!scoreboard) return;

    const completed = [
      'COMPLETED',
      'COMPLETED_MATCH',
      'FINISHED',
      'COMPLETE',
    ].includes(String(scoreboard.status).toUpperCase());

    const hasResult = Boolean(scoreboard.result?.trim());

    if (
      !completed ||
      !hasResult ||
      shownWinnerCycle.current === scoreboard.cycleNumber
    ) {
      return;
    }

    shownWinnerCycle.current = scoreboard.cycleNumber;
    setWinnerVisible(true);
  }, [
    scoreboard?.status,
    scoreboard?.result,
    scoreboard?.cycleNumber,
  ]);

  // Automatically hide the winner card after 3 seconds.
  // This timer is independent of scoreboard polling.
  useEffect(() => {
    if (!winnerVisible) return;

    const timer = setTimeout(() => {
      setWinnerVisible(false);
    }, 3000);

    return () => {
      clearTimeout(timer);
    };
  }, [winnerVisible]);

  const teamScore = (team: string) => {
    const teamBalls = getTeamBalls(team);
    const calculated = summary(teamBalls);

    if (scoreboard && team === scoreboard.battingTeam) {
      return {
        runs: scoreboard.runs,
        wickets: scoreboard.wickets,
        overs: scoreboard.overs,
        rr: Number(scoreboard.runRate || 0).toFixed(2),
        played: true,
      };
    }

    return {
      ...calculated,
      played: teamBalls.length > 0,
    };
  };

  const renderScorecard = (team: string) => {
    const innings = inningsForTeam(team);
    const teamBalls = getTeamBalls(team);
    const score = card(teamBalls);

    if (!teamBalls.length) {
      return (
        <div className="scorecard-empty">
          <span className="scorecard-empty-icon">🏏</span>
          <strong>{team}</strong>
          <p>
            {innings === 2 && currentInnings === 1
              ? 'Yet to bat'
              : 'Waiting for innings data'}
          </p>
        </div>
      );
    }

    return (
      <section className="team-scorecard">
        <div className="scorecard-title">
          <div>
            <span className="eyebrow">INNINGS {innings}</span>
            <h2>{team}</h2>
          </div>

          <span className="scorecard-total">
            {teamScore(team).runs}/{teamScore(team).wickets}
          </span>
        </div>

        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Batter</th>
                <th>R</th>
                <th>B</th>
              </tr>
            </thead>

            <tbody>
              {score.bat.map(([name, player]) => (
                <tr key={name}>
                  <td>{name}{player.out ? '' : ' *'}</td>
                  <td>{player.r}</td>
                  <td>{player.b}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <h3 className="scorecard-subtitle">Bowling</h3>

        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>Bowler</th>
                <th>Runs</th>
                <th>W</th>
              </tr>
            </thead>

            <tbody>
              {score.bowl.map(([name, player]) => (
                <tr key={name}>
                  <td>{name}</td>
                  <td>{player.r}</td>
                  <td>{player.w}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    );
  };

  const navItems = [
    'Live',
    teams[0],
    teams[1],
    'Predict',
    'Chat',
    'Leaders',
    'Ask',
  ];

  return (
    <div className="match-page">
      <div className="match-kicker">
        <span className="live-pill">
          <i /> LIVE
        </span>

        <span className="muted">MATCH CENTRE · {id}</span>

        <span className="connection-status">{status}</span>
      </div>

      <section className="score-hero" aria-live="polite">
        <div className="score-hero-heading">
          <span className="eyebrow">LIVE MATCH CENTRE</span>

          <span className="live-pill">
            <i /> LIVE NOW
          </span>
        </div>

        <div className="team-score-overview">
          {teams.map((team, index) => {
            const score = teamScore(team);

            return (
              <div className="overview-team" key={team}>
                <span className={`team-crest ${index ? 'away' : ''}`}>
                  {team.slice(0, 3).toUpperCase()}
                </span>

                <strong>{team}</strong>

                <span className="overview-score">
                  {score.played
                    ? `${score.runs}/${score.wickets}`
                    : 'Yet to bat'}
                </span>

                <small>
                  {score.played ? `${score.overs} overs` : '—'}
                </small>
              </div>
            );
          })}
        </div>

        <div className="score-meta">
          <span>
            INNINGS <b>{currentInnings} / 2</b>
          </span>

          <span>
            RUN RATE{' '}
            <b>
              {scoreboard?.runRate?.toFixed(2) ?? currentSummary.rr}
            </b>
          </span>

          <span>
            LAST BALL{' '}
            <b>
              {last ? `${last.over + 1}.${last.ball}` : '—'}
            </b>
          </span>
        </div>

        {scoreError && (
          <p className="score-warning" role="status">
            {scoreError}
          </p>
        )}
      </section>

      <div className="match-toolbar">
        <div>
          <span className="eyebrow">LIVE COVERAGE</span>

          <h1>
            {teams[0]}{' '}
            <span className="gradient-text">vs</span>{' '}
            {teams[1]}
          </h1>
        </div>

        <div className="toolbar-actions">
          <button
            className={`toggle-btn ${
              commentaryEnabled ? 'selected' : ''
            }`}
            disabled={prefBusy || !prefLoaded}
            onClick={toggleCommentary}
          >
            AI commentary{' '}
            {prefLoaded
              ? commentaryEnabled
                ? 'ON'
                : 'OFF'
              : '...'}
          </button>

          <button
            className={`toggle-btn ${voice.on ? 'selected' : ''}`}
            onClick={voice.toggle}
          >
            Voice {voice.on ? 'ON' : 'OFF'}
          </button>
        </div>
      </div>

      <div
        className="tabs"
        role="tablist"
        aria-label="Match sections"
      >
        {navItems.map(item => (
          <button
            key={item}
            role="tab"
            aria-selected={tab === item}
            onClick={() => setTab(item)}
          >
            {item}
          </button>
        ))}
      </div>

      {recap && (
        <section className="panel recap-panel">
          <span className="eyebrow">INNINGS RECAP</span>

          <h3>Innings {recap.innings}</h3>

          <p>{recap.text}</p>

          {recap.highlights?.length ? (
            <ul>
              {recap.highlights.map(item => (
                <li key={item}>{item}</li>
              ))}
            </ul>
          ) : null}
        </section>
      )}

      {tab === 'Live' && (
        <div className="content-grid">
          <section className="panel feed-panel">
            <div className="section-heading">
              <div>
                <span className="eyebrow">BALL BY BALL</span>
                <h2>Live commentary</h2>
              </div>

              <span className="muted">
                {balls.length} deliveries
              </span>
            </div>

            {balls.length ? (
              <>
                <ol className="ball-feed">
                  {commentaryItems.map(ball => (
                    <BallFeedItem
                      key={ball.seq}
                      ball={ball}
                      commentaryEnabled={commentaryEnabled}
                    />
                  ))}
                </ol>

                {totalCommentaryPages > 1 && (
                  <div className="ball-feed-pagination">
                    <button
                      type="button"
                      className="pagination-nav"
                      disabled={safeCommentaryPage === 1}
                      onClick={() =>
                        setCommentaryPage(page =>
                          Math.max(1, page - 1)
                        )
                      }
                    >
                      ← Previous
                    </button>

                    <div
                      className="pagination-scroll"
                      aria-label="Commentary pages"
                    >
                      <div className="pagination-pages">
                        {Array.from(
                          { length: totalCommentaryPages },
                          (_, index) => index + 1
                        ).map(page => (
                          <button
                            key={page}
                            type="button"
                            className={
                              safeCommentaryPage === page
                                ? 'active'
                                : ''
                            }
                            aria-current={
                              safeCommentaryPage === page
                                ? 'page'
                                : undefined
                            }
                            onClick={() => setCommentaryPage(page)}
                          >
                            {page}
                          </button>
                        ))}
                      </div>
                    </div>

                    <button
                      type="button"
                      className="pagination-nav"
                      disabled={
                        safeCommentaryPage === totalCommentaryPages
                      }
                      onClick={() =>
                        setCommentaryPage(page =>
                          Math.min(totalCommentaryPages, page + 1)
                        )
                      }
                    >
                      Next →
                    </button>
                  </div>
                )}
              </>
            ) : (
              <div className="empty-state">
                Waiting for the next delivery...
              </div>
            )}
          </section>

          <aside className="panel commentary-side">
            <span className="eyebrow">MATCH MOMENT</span>

            <h3>
              {commentaryEnabled ? 'AI commentary' : 'Ball update'}
            </h3>

            <p>
              {commentaryEnabled
                ? latestCommentary ??
                  'Waiting for generated commentary...'
                : last
                  ? `${last.bowler} to ${
                      last.striker ?? last.batter ?? 'Batter'
                    }`
                  : 'The match feed will appear here.'}
            </p>

            <span className="muted">
              Commentary is generated from recorded ball data.
            </span>
          </aside>
        </div>
      )}

      {(tab === teams[0] || tab === teams[1]) && (
        <div className="scorecard-layout">
          {renderScorecard(tab)}
        </div>
      )}

      {tab === 'Predict' && (
        <Predict id={id} balls={balls} visible />
      )}

      {tab === 'Chat' && (
        <Chat
          id={id}
          cycleNumber={scoreboard?.cycleNumber}
          messages={chat}
        />
      )}

      {tab === 'Leaders' && (
        <Leaderboard id={id} over={last?.over} />
      )}

      {tab === 'Ask' && <Ask id={id} />}

      {/* Winner celebration */}
      {winnerVisible && (
        <div
          className="winner-backdrop"
          role="dialog"
          aria-modal="true"
          aria-label="Match result"
        >
          <div className="winner-card">
            <div className="winner-icon">🏆</div>

            <span className="eyebrow">FULL TIME</span>

            <h2>Match completed</h2>

            <p className="winner-result">
              {scoreboard?.result}
            </p>

            <div className="winner-score">
              {teams.map(team => {
                const score = teamScore(team);

                return (
                  <div key={team}>
                    <strong>
                      {score.runs}/{score.wickets}
                    </strong>

                    <span>{team}</span>
                  </div>
                );
              })}
            </div>

            <span className="winner-caption">
              What a match!
            </span>
          </div>
        </div>
      )}

      <div className="audio-dock">
        <div>
          <b>
            {voice.on
              ? 'Voice commentary playing'
              : 'Krikbuzz Live'}
          </b>

          <p>
            {latestCommentary ??
              'Stay close to every delivery.'}
          </p>
        </div>

        <button
          className="round"
          aria-label={
            voice.on
              ? 'Stop voice commentary'
              : 'Play voice commentary'
          }
          onClick={voice.toggle}
        >
          {voice.on ? 'Ⅱ' : '▶'}
        </button>
      </div>
    </div>
  );
}

function BallFeedItem({
  ball,
  commentaryEnabled,
}: {
  ball: Ball;
  commentaryEnabled: boolean;
}) {
  const runs = total(ball);
  const label = ball.wicket ? 'W' : runs;

  return (
    <li className="ball-feed-item">
      <span
        className={`ball-chip ${
          ball.wicket
            ? 'wicket-chip'
            : runs === 4
              ? 'four-chip'
              : runs === 6
                ? 'six-chip'
                : ''
        }`}
      >
        {label}
      </span>

      <div>
        <small>
          OVER {ball.over + 1}.{ball.ball} · {ball.bowler} to{' '}
          {ball.striker ?? ball.batter ?? 'Batter'}
        </small>

        <p>
          {commentaryEnabled
            ? ball.commentary ||
              'Commentary is being prepared...'
            : `${ball.bowler} to ${
                ball.striker ?? ball.batter ?? 'Batter'
              }`}
        </p>
      </div>
    </li>
  );
}
