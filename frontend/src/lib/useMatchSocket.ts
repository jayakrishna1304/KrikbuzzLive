
import { useEffect, useRef, useState } from 'react';

import { WS, EP } from '../config';
import { api } from './api';

import type { Ball, ChatMsg, Recap } from '../types';

type SocketState = {
  balls: Ball[];
  chat: ChatMsg[];
  status: string;
  summary?: Recap;
};

type ChatHistoryResponse = {
  messages: ChatMsg[];
};

function normalizeBall(raw: any): Ball {
  return {
    ...raw,
    seq: Number(raw.seq),
    innings: Number(raw.innings ?? raw.inningsNumber ?? 1),
    over: Number(raw.over ?? raw.overNumber ?? 0),
    ball: Number(raw.ball ?? raw.ballNumber ?? 0),
    batter:
      raw.batter ??
      raw.strikerName ??
      raw.striker ??
      raw.batsman ??
      'Unknown batter',
    striker:
      raw.striker ??
      raw.strikerName ??
      raw.batter ??
      raw.batsman ??
      'Unknown batter',
    runs: Number(raw.runs ?? raw.batsmanRuns ?? 0),
    batsmanRuns: Number(raw.batsmanRuns ?? raw.runs ?? 0),
    totalRuns: Number(
      raw.totalRuns ?? raw.runs ?? raw.batsmanRuns ?? 0
    ),
    extras: Number(raw.extras ?? 0),
    extraType: String(raw.extraType ?? '')
      .toLowerCase()
      .replace(/_/g, '-'),
    wicket: Boolean(raw.wicket),
  };
}

function normalizeChat(raw: any): ChatMsg {
  return {
    id: raw.id != null ? String(raw.id) : undefined,
    name: raw.name ?? raw.user?.name ?? 'Fan',
    user: raw.user
      ? { name: raw.user.name }
      : undefined,
    text: String(raw.text ?? raw.message ?? ''),
    createdAt: raw.createdAt,
  };
}

function getChatId(message: ChatMsg): number {
  return Number(message.id ?? 0);
}

export function useMatchSocket(
  matchId: string,
  cycleNumber?: number
) {
  const [state, setState] = useState<SocketState>({
    balls: [],
    chat: [],
    status: 'connecting',
  });

  const lastSeqRef = useRef(0);
  const lastChatIdRef = useRef(0);

  const waitingBallsRef = useRef(new Map<number, Ball>());
  const pendingCommentaryRef = useRef(new Map<number, string>());
  const ballsRef = useRef<Ball[]>([]);
  const recoveringBallsRef = useRef(false);

  useEffect(() => {
    let socket: WebSocket | undefined;
    let reconnectTimer: ReturnType<typeof setTimeout> | undefined;

    let retryCount = 0;
    let stopped = false;

    const token = localStorage.getItem('token');

    lastSeqRef.current = 0;
    lastChatIdRef.current = 0;

    waitingBallsRef.current.clear();
    pendingCommentaryRef.current.clear();
    ballsRef.current = [];
    recoveringBallsRef.current = false;

    setState({
      balls: [],
      chat: [],
      status: 'connecting',
    });

    // -----------------------------------------------
    // Update ball history without duplicates
    // -----------------------------------------------

    const updateBalls = (incoming: Ball[]) => {
      if (!incoming.length || stopped) return;

      const bySeq = new Map<number, Ball>();

      ballsRef.current.forEach(ball => {
        bySeq.set(ball.seq, ball);
      });

      incoming.forEach(ball => {
        const existing = bySeq.get(ball.seq);
        const pending = pendingCommentaryRef.current.get(ball.seq);

        bySeq.set(ball.seq, {
          ...existing,
          ...ball,
          commentary:
            pending ??
            ball.commentary ??
            existing?.commentary,
        });

        pendingCommentaryRef.current.delete(ball.seq);
      });

      const merged = Array.from(bySeq.values())
        .sort((a, b) => a.seq - b.seq)
        .slice(-500);

      ballsRef.current = merged;

      setState(previous => ({
        ...previous,
        balls: merged,
      }));
    };

    // -----------------------------------------------
    // Process deliveries in sequence order
    // -----------------------------------------------

    const drainWaitingBalls = () => {
      const ready: Ball[] = [];

      while (
        waitingBallsRef.current.has(lastSeqRef.current + 1)
      ) {
        const nextSeq = lastSeqRef.current + 1;
        const nextBall = waitingBallsRef.current.get(nextSeq);

        if (!nextBall) break;

        waitingBallsRef.current.delete(nextSeq);
        lastSeqRef.current = nextSeq;
        ready.push(nextBall);
      }

      updateBalls(ready);
    };

    // -----------------------------------------------
    // Recover missed balls
    // -----------------------------------------------

    const recoverMissingBalls = async () => {
      if (recoveringBallsRef.current || stopped) return;

      recoveringBallsRef.current = true;

      try {
        const data = await api<{ balls: any[] } | any[]>(
          EP.balls(matchId, lastSeqRef.current)
        );

        if (stopped) return;

        const rows = Array.isArray(data)
          ? data
          : data.balls ?? [];

        rows
          .map(normalizeBall)
          .filter(ball =>
            Number.isFinite(ball.seq) &&
            ball.seq > lastSeqRef.current &&
            (
              cycleNumber == null ||
              Number((ball as any).cycleNumber) === cycleNumber
            )
          )
          .sort((a, b) => a.seq - b.seq)
          .forEach(ball => {
            waitingBallsRef.current.set(ball.seq, ball);
          });

        drainWaitingBalls();
      } catch (error) {
        console.error('Missed ball recovery failed:', error);
      } finally {
        recoveringBallsRef.current = false;
      }
    };

    const processBall = (ball: Ball) => {
      if (
        !Number.isFinite(ball.seq) ||
        ball.seq <= 0 ||
        ball.seq <= lastSeqRef.current
      ) {
        return;
      }

      if (
        cycleNumber != null &&
        Number((ball as any).cycleNumber) !== cycleNumber
      ) {
        // Ignore balls belonging to an older or different cycle.
        // Advance the sequence so old-cycle deliveries don't
        // create a permanent sequence gap.
        lastSeqRef.current = Math.max(
          lastSeqRef.current,
          ball.seq
        );
        drainWaitingBalls();
        return;
      }

      waitingBallsRef.current.set(ball.seq, ball);
      drainWaitingBalls();

      if (
        waitingBallsRef.current.size > 0 &&
        !waitingBallsRef.current.has(lastSeqRef.current + 1)
      ) {
        void recoverMissingBalls();
      }
    };

    // -----------------------------------------------
    // Load persisted ball history
    // -----------------------------------------------

    const loadBallHistory = async () => {
      try {
        const data = await api<{ balls: any[] } | any[]>(
          EP.balls(matchId, 0)
        );

        if (stopped) return;

        const rows = Array.isArray(data)
          ? data
          : data.balls ?? [];

        const normalized = rows
          .map(normalizeBall)
          .filter(ball =>
            Number.isFinite(ball.seq) &&
            ball.seq > 0 &&
            (
              cycleNumber == null ||
              Number((ball as any).cycleNumber) === cycleNumber
            )
          )
          .sort((a, b) => a.seq - b.seq);

        if (!normalized.length) return;

        updateBalls(normalized);

        lastSeqRef.current = Math.max(
          lastSeqRef.current,
          normalized[normalized.length - 1].seq
        );
      } catch (error) {
        console.error('Ball history request failed:', error);
      }
    };

    // -----------------------------------------------
    // Load chat history for the current cycle only
    // -----------------------------------------------

    const loadChatHistory = async (afterId?: number) => {
      if (cycleNumber == null) return;

      try {
        const params = new URLSearchParams();

        params.set('cycleNumber', String(cycleNumber));
        params.set('limit', afterId ? '100' : '50');

        if (afterId) {
          params.set('afterId', String(afterId));
        }

        const data = await api<ChatHistoryResponse>(
          `${EP.chat(matchId)}?${params.toString()}`
        );

        if (stopped) return;

        const messages = Array.isArray(data.messages)
          ? data.messages
              .filter(message =>
                Number((message as any).cycleNumber) === cycleNumber
              )
              .map(normalizeChat)
          : [];

        if (!messages.length) return;

        const highestId = Math.max(
          ...messages.map(getChatId)
        );

        lastChatIdRef.current = Math.max(
          lastChatIdRef.current,
          highestId
        );

        setState(previous => {
          const byId = new Map<string, ChatMsg>();

          previous.chat.forEach(message => {
            if (message.id != null) {
              byId.set(String(message.id), message);
            }
          });

          messages.forEach(message => {
            if (message.id != null) {
              byId.set(String(message.id), message);
            }
          });

          const merged = Array.from(byId.values())
            .sort(
              (a, b) => getChatId(a) - getChatId(b)
            );

          return {
            ...previous,
            chat: merged.slice(-100),
          };
        });
      } catch (error) {
        console.error('Chat history request failed:', error);
        throw error;
      }
    };

    // -----------------------------------------------
    // Process incoming chat messages
    // -----------------------------------------------

    const processChat = (raw: any) => {
      if (cycleNumber == null) return;

      // Never display messages from a different cycle.
      if (Number(raw.cycleNumber) !== cycleNumber) return;

      const message = normalizeChat(raw);

      if (!message.text.trim()) return;

      const messageId = getChatId(message);

      if (messageId > 0) {
        lastChatIdRef.current = Math.max(
          lastChatIdRef.current,
          messageId
        );
      }

      setState(previous => {
        const duplicate =
          message.id != null &&
          previous.chat.some(
            item => String(item.id) === String(message.id)
          );

        if (duplicate) return previous;

        return {
          ...previous,
          chat: [...previous.chat, message].slice(-100),
        };
      });
    };

    // -----------------------------------------------
    // Process AI commentary
    // -----------------------------------------------

    const processCommentary = (message: any) => {
      const seq = Number(message.seq);

      const commentary = String(
        message.text ?? message.commentary ?? ''
      ).trim();

      if (
        !Number.isFinite(seq) ||
        seq <= 0 ||
        !commentary
      ) {
        return;
      }

      const exists = ballsRef.current.some(
        ball => ball.seq === seq
      );

      if (!exists) {
        pendingCommentaryRef.current.set(seq, commentary);
        return;
      }

      const updated = ballsRef.current.map(ball =>
        ball.seq === seq
          ? { ...ball, commentary }
          : ball
      );

      ballsRef.current = updated;

      setState(previous => ({
        ...previous,
        balls: updated,
      }));
    };

    // -----------------------------------------------
    // WebSocket connection
    // -----------------------------------------------

    const connect = () => {
      if (stopped) return;

      const params = new URLSearchParams();

      params.set('matchId', matchId);
      params.set('since', String(lastSeqRef.current));

      if (token) {
        params.set('token', token);
      }

      socket = new WebSocket(`${WS}?${params.toString()}`);

      socket.onopen = () => {
        retryCount = 0;

        setState(previous => ({
          ...previous,
          status: 'live',
        }));
      };

      socket.onmessage = event => {
        let message: any;

        try {
          message = JSON.parse(event.data);
        } catch {
          console.error('Invalid WebSocket message:', event.data);
          return;
        }

        if (
          message.type === 'ball' ||
          (
            message.type == null &&
            message.seq != null
          )
        ) {
          processBall(
            normalizeBall(message.ball ?? message)
          );
          return;
        }

        if (message.type === 'commentary') {
          processCommentary(message);
          return;
        }

        if (message.type === 'chat') {
          processChat(message);
          return;
        }

        if (message.type === 'summary') {
          setState(previous => ({
            ...previous,
            summary: message as Recap,
          }));
        }
      };

      socket.onerror = () => {
        socket?.close();
      };

      socket.onclose = () => {
        if (stopped) return;

        setState(previous => ({
          ...previous,
          status: 'reconnecting',
        }));

        const delay = Math.min(
          1000 * 2 ** retryCount,
          10000
        );

        retryCount += 1;

        reconnectTimer = setTimeout(async () => {
          if (stopped) return;

          try {
            await Promise.all([
              loadChatHistory(
                lastChatIdRef.current || undefined
              ),
              recoverMissingBalls(),
            ]);
          } catch {
            // A later reconnect will retry history recovery.
          }

          if (!stopped) connect();
        }, delay);
      };
    };

    // -----------------------------------------------
    // Initial loading
    // -----------------------------------------------

    const initialize = async () => {
      await Promise.all([
        loadBallHistory(),
        loadChatHistory(),
      ]);

      if (!stopped) {
        connect();
      }
    };

    void initialize();

    return () => {
      stopped = true;

      if (reconnectTimer) {
        clearTimeout(reconnectTimer);
      }

      socket?.close();

      waitingBallsRef.current.clear();
      pendingCommentaryRef.current.clear();
      ballsRef.current = [];
    };
  }, [matchId, cycleNumber]);

  return state;
}
