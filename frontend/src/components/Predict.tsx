
import {
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';

import { api } from '../lib/api';
import { EP } from '../config';
import { useApp } from '../app-context';

const BUCKETS = ['0-5', '6-10', '11+'] as const;

type NextPrediction = {
  matchId: string;
  cycleNumber: number;
  innings: number;
  over: number;
  open: boolean;
  buckets: string[];
  myBucket: string | null;
};

type PredictionResult = {
  id: number;
  matchId: string;
  cycleNumber: number;
  innings: number;
  over: number;
  bucket: string;
  status: 'PENDING' | 'SCORED' | string;
  points: number;
  createdAt: string;
};

type AnimationType = 'perfect' | 'close' | 'missed';

type PredictionAnimation = {
  id: number;
  points: number;
  type: AnimationType;
};

export default function Predict({
  id,
  balls,
  visible,
}: {
  id: string;
  balls: any[];
  visible: boolean;
}) {
  const { toast } = useApp();

  const [target, setTarget] = useState<NextPrediction | null>(null);
  const [history, setHistory] = useState<PredictionResult[]>([]);
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Current animation and pending animation queue.
  const [animation, setAnimation] =
    useState<PredictionAnimation | null>(null);

  const [animationQueue, setAnimationQueue] =
    useState<PredictionAnimation[]>([]);

  // Track prediction status transitions to avoid duplicate animations.
  const animatedIds = useRef<Set<number>>(new Set());
  const previousStatuses = useRef<Map<number, string>>(new Map());

  const refreshInProgress = useRef(false);
  const activeRef = useRef(false);

  const loadTarget = useCallback(async () => {
    const data = await api<NextPrediction>(
      `${EP.predictions(id)}/next`
    );

    if (activeRef.current) {
      setTarget(data);
    }
  }, [id]);

  const loadHistory = useCallback(async () => {
    const data = await api<PredictionResult[]>(
      `${EP.predictions(id)}/mine`
    );

    if (!activeRef.current) return;

    const predictions = Array.isArray(data) ? data : [];

    const newlyScored: PredictionAnimation[] = [];

    predictions.forEach(prediction => {
      const currentStatus = String(prediction.status).toUpperCase();

      const previousStatus =
        previousStatuses.current.get(prediction.id);

      const hasTransitioned =
        currentStatus === 'SCORED' &&
        previousStatus === 'PENDING';

      if (
        hasTransitioned &&
        !animatedIds.current.has(prediction.id)
      ) {
        animatedIds.current.add(prediction.id);

        // Points are always taken from the backend.
        const points = Number(prediction.points);

        const type: AnimationType =
          points === 10
            ? 'perfect'
            : points === 3
              ? 'close'
              : 'missed';

        newlyScored.push({
          id: prediction.id,
          points,
          type,
        });
      }

      previousStatuses.current.set(
        prediction.id,
        currentStatus
      );
    });

    // Queue all newly scored predictions instead of overwriting
    // an animation when several predictions are scored together.
    if (newlyScored.length > 0) {
      newlyScored.sort((a, b) => a.id - b.id);

      setAnimationQueue(queue => [
        ...queue,
        ...newlyScored,
      ]);
    }

    setHistory(predictions);
  }, [id]);

  const refresh = useCallback(async () => {
    if (refreshInProgress.current || !activeRef.current) return;

    refreshInProgress.current = true;

    try {
      await Promise.all([
        loadTarget(),
        loadHistory(),
      ]);

      if (activeRef.current) {
        setError('');
      }
    } catch (err: unknown) {
      if (activeRef.current) {
        setError(
          err instanceof Error
            ? err.message
            : 'Unable to refresh predictions'
        );
      }
    } finally {
      refreshInProgress.current = false;

      if (activeRef.current) {
        setLoading(false);
      }
    }
  }, [loadTarget, loadHistory]);

  // Load prediction data and poll while the Predict tab is visible.
  useEffect(() => {
    if (!visible) {
      activeRef.current = false;
      return;
    }

    activeRef.current = true;

    void refresh();

    const interval = window.setInterval(() => {
      void refresh();
    }, 3000);

    return () => {
      activeRef.current = false;
      window.clearInterval(interval);
    };
  }, [visible, refresh]);

  // Start the next queued animation when the current one finishes.
  useEffect(() => {
    if (!visible || animation || animationQueue.length === 0) {
      return;
    }

    setAnimation(animationQueue[0]);

    setAnimationQueue(queue => queue.slice(1));
  }, [visible, animation, animationQueue]);

  // Each prediction result animation lasts 2.2 seconds.
  useEffect(() => {
    if (!animation) return;

    const timer = window.setTimeout(() => {
      setAnimation(null);
    }, 2200);

    return () => {
      window.clearTimeout(timer);
    };
  }, [animation]);

  // Find the prediction belonging to the currently available over.
  const currentPrediction = useMemo(() => {
    if (!target) return null;

    return (
      history.find(
        prediction =>
          prediction.cycleNumber === target.cycleNumber &&
          prediction.innings === target.innings &&
          prediction.over === target.over
      ) ?? null
    );
  }, [history, target]);

  // Keep pending predictions visible even when the target moves
  // to another over.
  const pendingPrediction = useMemo(() => {
    return (
      [...history]
        .filter(
          prediction =>
            String(prediction.status).toUpperCase() === 'PENDING'
        )
        .sort((a, b) => b.id - a.id)[0] ?? null
    );
  }, [history]);

  // Most recently evaluated prediction.
  const latestResult = useMemo(() => {
    return (
      [...history]
        .filter(
          prediction =>
            String(prediction.status).toUpperCase() === 'SCORED'
        )
        .sort((a, b) => b.id - a.id)[0] ?? null
    );
  }, [history]);

  // Keep the active animation connected to its backend result.
  const resultPrediction = useMemo(() => {
    if (animation) {
      const animatedPrediction = history.find(
        prediction => prediction.id === animation.id
      );

      if (animatedPrediction) {
        return animatedPrediction;
      }
    }

    return currentPrediction;
  }, [animation, history, currentPrediction]);

  // Preserve the selected bucket while its prediction is pending.
  const selectedBucket =
    currentPrediction?.bucket ??
    pendingPrediction?.bucket ??
    target?.myBucket ??
    null;

  const completed =
    String(currentPrediction?.status ?? '').toUpperCase() === 'SCORED';

  const resultCompleted =
    String(resultPrediction?.status ?? '').toUpperCase() === 'SCORED';

  const resultPoints = resultPrediction?.points ?? 0;

  const shouldAnimate =
    animation !== null &&
    animation.id === resultPrediction?.id;

  const resultType: AnimationType =
    shouldAnimate
      ? animation.type
      : resultPoints === 10
        ? 'perfect'
        : resultPoints === 3
          ? 'close'
          : 'missed';

  const pick = async (bucket: string) => {
    if (
      !target ||
      !target.open ||
      selectedBucket ||
      busy
    ) {
      return;
    }

    setBusy(true);
    setError('');

    try {
      await api(
        EP.predictions(id),
        {
          cycleNumber: target.cycleNumber,
          innings: target.innings,
          over: target.over,
          bucket,
        }
      );

      toast(`Prediction locked: ${bucket}`, 'ok');

      // Immediately refresh after saving.
      await refresh();
    } catch (err: unknown) {
      const message =
        err instanceof Error
          ? err.message
          : 'Prediction failed';

      setError(message);
      toast(message);

      await refresh();
    } finally {
      setBusy(false);
    }
  };

  if (!visible) return null;

  if (loading) {
    return (
      <section className="prediction-panel">
        <div className="prediction-loading">
          <span className="prediction-spinner" />
          Loading prediction...
        </div>
      </section>
    );
  }

  if (error && !target) {
    return (
      <section className="prediction-panel" role="alert">
        <p>{error}</p>

        <button
          type="button"
          onClick={() => {
            setLoading(true);
            void refresh();
          }}
        >
          Retry
        </button>
      </section>
    );
  }

  if (!target) {
    return (
      <section className="prediction-panel">
        <p>Prediction is currently unavailable.</p>
      </section>
    );
  }

  const waitingForResult =
    !!pendingPrediction ||
    (
      !!currentPrediction &&
      String(currentPrediction.status).toUpperCase() === 'PENDING'
    );

  return (
    <section className="prediction-panel">

      <div className="prediction-heading">
        <div>
          <span className="prediction-eyebrow">
            FAN PREDICTION
          </span>

          <h3>Runs in over {target.over + 1}?</h3>

          <p>
            Innings {target.innings} · Predict the total runs
          </p>
        </div>

        <span
          className={`prediction-status ${
            target.open ? 'is-open' : 'is-closed'
          }`}
        >
          {target.open ? 'OPEN' : 'LOCKED'}
        </span>
      </div>

      <div className="prediction-buckets">
        {BUCKETS.map(bucket => {
          const available = target.buckets.includes(bucket);
          const selected = selectedBucket === bucket;

          return (
            <button
              type="button"
              key={bucket}
              className={`prediction-bucket ${
                selected ? 'selected' : ''
              }`}
              disabled={
                busy ||
                !target.open ||
                !!selectedBucket ||
                !available
              }
              onClick={() => void pick(bucket)}
            >
              <span>{bucket}</span>

              {selected && (
                <span className="prediction-check">✓</span>
              )}
            </button>
          );
        })}
      </div>

      {selectedBucket && (
        <div className="prediction-locked">
          <span className="prediction-check-icon">✓</span>

          <div>
            <strong>
              {completed
                ? 'Prediction evaluated'
                : 'Prediction locked'}
            </strong>

            <p>Your prediction: {selectedBucket} runs</p>
          </div>
        </div>
      )}

      {!selectedBucket && !target.open && (
        <div className="prediction-locked">
          Predictions are closed for this over.
        </div>
      )}

      {/* Prediction result and celebration. */}
      {resultCompleted && resultPrediction && (
        <div
          key={resultPrediction.id}
          className={`prediction-result prediction-${resultType}`}
        >
          <div>
            <strong>
              {resultType === 'perfect'
                ? 'Perfect prediction!'
                : resultType === 'close'
                  ? 'Close prediction!'
                  : 'Prediction missed!'}
            </strong>

            <p>
              {resultType === 'perfect'
                ? 'Amazing! You predicted it exactly.'
                : resultType === 'close'
                  ? 'Great try! You were close.'
                  : 'Better luck on the next over!'}
            </p>
          </div>

          <div
            key={`${resultPrediction.id}-${shouldAnimate}`}
            className={`prediction-points points-${resultType} ${
              shouldAnimate ? 'points-pop' : ''
            }`}
          >
            {resultPoints > 0 ? '+' : ''}{resultPoints}
            <small>POINTS</small>
          </div>
        </div>
      )}

      {/* Keep waiting visible until the backend scores the prediction. */}
      {waitingForResult && (
        <p
          className="prediction-waiting"
          role="status"
          aria-live="polite"
        >
          <span className="prediction-pulse" />
          Waiting for the over to finish...
        </p>
      )}

      {latestResult && (
        <div className="prediction-history">
          <span>LAST RESULT</span>

          <div>
            <strong>
              Innings {latestResult.innings} · Over {latestResult.over + 1}
            </strong>

            <span>
              {latestResult.bucket} · {latestResult.points} points
            </span>
          </div>
        </div>
      )}

      {busy && (
        <p
          className="prediction-saving"
          role="status"
          aria-live="polite"
        >
          <span className="prediction-spinner" />
          Saving your prediction...
        </p>
      )}

      {error && target && (
        <p className="prediction-error" role="alert">
          {error}
        </p>
      )}

    </section>
  );
}
