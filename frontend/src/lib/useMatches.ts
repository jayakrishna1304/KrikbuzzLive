
import { useCallback, useEffect, useState } from 'react';

import { api } from './api';
import { EP, DEMO } from '../config';
import type { MatchInfo } from '../types';

export const isLive = (match: MatchInfo) =>
  String(match.id) === DEMO ||
  match.status?.toLowerCase() === 'live';

interface MatchesState {
  list: MatchInfo[] | null;
  error: string;
  loading: boolean;
}

export function useMatches() {
  const [state, setState] = useState<MatchesState>({
    list: null,
    error: '',
    loading: true,
  });

  const loadMatches = useCallback(async () => {
    setState(previous => ({
      ...previous,
      loading: true,
      error: '',
    }));

    try {
      const data = await api<
        MatchInfo[] | { matches?: MatchInfo[] }
      >(EP.matches);

      const rows = Array.isArray(data)
        ? data
        : data.matches ?? [];

      const list = rows.map(match => ({
        ...match,
        teamA: match.teamA ?? match.teamOne,
        teamB: match.teamB ?? match.teamTwo,
      }));

      setState({
        list,
        error: '',
        loading: false,
      });
    } catch (error: unknown) {
      const message =
        error instanceof Error
          ? error.message
          : 'Unable to load matches.';

      setState(previous => ({
        ...previous,
        error: message,
        loading: false,
      }));
    }
  }, []);

  useEffect(() => {
    void loadMatches();

    const interval = window.setInterval(() => {
      void loadMatches();
    }, 15000);

    return () => window.clearInterval(interval);
  }, [loadMatches]);

  return {
    ...state,
    refresh: loadMatches,
  };
}
