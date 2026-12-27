
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useRef,
  useState,
} from 'react';

import type { ReactNode } from 'react';

import { api } from './lib/api';
import type { User } from './types';

type ToastKind = 'ok' | 'error';

type Snack = {
  text: string;
  kind: ToastKind;
  id: number;
};

type App = {
  user: User | null;
  isAuthenticated: boolean;
  auth: (path: string, body: object) => Promise<void>;
  logout: () => void;
  toast: (text: string, kind?: ToastKind) => void;
};

type AuthResponse = {
  token: string;
  user: {
    id?: string | number;
    name: string;
    email: string;
    role?: string;
  };
};

const Ctx = createContext<App | null>(null);

export const useApp = () => {
  const context = useContext(Ctx);

  if (!context) {
    throw new Error(
      'useApp must be used inside AppProvider'
    );
  }

  return context;
};

// Normalize backend role into frontend role.
function normalizeUser(raw: AuthResponse['user']): User {
  const role = String(raw?.role ?? 'FAN').toUpperCase();

  return {
    id: raw?.id,
    name: raw?.name ?? '',
    email: raw?.email ?? '',
    role: role === 'ADMIN' ? 'admin' : 'fan',
  };
}

// Safely retrieve user from localStorage.
function getStoredUser(): User | null {
  try {
    const raw = localStorage.getItem('user');

    if (!raw) return null;

    const parsed = JSON.parse(raw);

    if (!parsed || typeof parsed !== 'object') {
      return null;
    }

    return normalizeUser(parsed);
  } catch {
    localStorage.removeItem('user');
    return null;
  }
}

export function AppProvider({
  children,
}: {
  children: ReactNode;
}) {
  const [user, setUser] = useState<User | null>(
    getStoredUser
  );

  const [snack, setSnack] = useState<Snack | null>(
    null
  );

  const [isAuthenticated, setIsAuthenticated] =
    useState(() => {
      return !!localStorage.getItem('token');
    });

  const timerRef = useRef<
    ReturnType<typeof setTimeout> | null
  >(null);

  // Display toast notifications.
  const toast = useCallback(
    (text: string, kind: ToastKind = 'error') => {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }

      const id = Date.now();

      setSnack({
        text,
        kind,
        id,
      });

      timerRef.current = setTimeout(() => {
        setSnack(current =>
          current?.id === id ? null : current
        );

        timerRef.current = null;
      }, 3500);
    },
    []
  );

  // Login and signup.
  const auth = useCallback(
    async (path: string, body: object) => {
      const data = await api<AuthResponse>(
        path,
        body,
        'POST'
      );

      if (!data?.token || !data?.user) {
        throw new Error(
          'Invalid authentication response from server.'
        );
      }

      const normalized = normalizeUser(data.user);

      localStorage.setItem('token', data.token);

      localStorage.setItem(
        'user',
        JSON.stringify(normalized)
      );

      setUser(normalized);
      setIsAuthenticated(true);
    },
    []
  );

  // Logout.
  const logout = useCallback(() => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');

    setUser(null);
    setIsAuthenticated(false);
    setSnack(null);

    if (timerRef.current) {
      clearTimeout(timerRef.current);
      timerRef.current = null;
    }
  }, []);

  // Clean up toast timer when provider unmounts.
  useEffect(() => {
    return () => {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }
    };
  }, []);

  return (
    <Ctx.Provider
      value={{
        user,
        isAuthenticated,
        auth,
        logout,
        toast,
      }}
    >
      {children}

      {snack && (
        <div
          key={snack.id}
          className={`snack ${snack.kind}`}
          role="alert"
          aria-live="assertive"
        >
          {snack.text}
        </div>
      )}
    </Ctx.Provider>
  );
}
