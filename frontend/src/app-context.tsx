import { createContext, useContext, useState } from 'react';
import { api } from './lib/api';
import type { User } from './types';
type App = { user: User | null; auth: (path: string, body: object) => Promise<void>; logout: () => void; toast: (text: string, kind?: 'ok' | 'error') => void };
const Ctx = createContext<App>(null as unknown as App);
export const useApp = () => useContext(Ctx);
export function AppProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(() => JSON.parse(localStorage.getItem('user') || 'null'));
  const [snack, setSnack] = useState<{ text: string; kind: string; id: number } | null>(null);
  const toast = (text: string, kind = 'error') => { const id = Date.now(); setSnack({ text, kind, id }); setTimeout(() => setSnack(s => s?.id === id ? null : s), 3500); };
  const auth = async (path: string, body: object) => {
    const d = await api(path, body);
    localStorage.setItem('token', d.token); localStorage.setItem('user', JSON.stringify(d.user)); setUser(d.user);
  };
  const logout = () => { localStorage.removeItem('token'); localStorage.removeItem('user'); setUser(null); };
  return <Ctx.Provider value={{ user, auth, logout, toast }}>{children}
    {snack && <div key={snack.id} className={`snack ${snack.kind}`} role="alert">{snack.text}</div>}</Ctx.Provider>;
}
