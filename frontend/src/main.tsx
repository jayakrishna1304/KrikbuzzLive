
import { createRoot } from 'react-dom/client';
import type { ReactNode } from 'react';
import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
  Outlet,
  NavLink,
} from 'react-router-dom';

import { AppProvider, useApp } from './app-context';

import AuthPage from './pages/AuthPage';
import Matches from './pages/Matches';
import Match from './pages/Match';
import Profile from './pages/Profile';
import Admin from './pages/Admin';

import './styles.css';

function Guard({ role }: { role?: 'admin' | 'fan' }) {
  const { user } = useApp();

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  if (role && user.role !== role) {
    return <Navigate to="/" replace />;
  }

  return <Outlet />;
}

function PublicRoute({ children }: { children: ReactNode }) {
  const { user } = useApp();

  if (user) {
    return <Navigate to="/" replace />;
  }

  return <>{children}</>;
}

function Layout() {
  const { user, logout } = useApp();

  return (
    <div className={user ? 'shell' : ''}>
      {user && (
        <nav className="side">
          <b className="logo">Krikbuzz Live</b>

          <NavLink to="/" end>
            🏠 Home
          </NavLink>

          <NavLink to="/profile">
            👤 Profile
          </NavLink>

          {user.role === 'admin' && (
            <NavLink to="/admin">
              ⚙️ Admin
            </NavLink>
          )}

          <button className="ghost" onClick={logout}>
            Log out
          </button>
        </nav>
      )}

      <main>
        <Outlet />
      </main>
    </div>
  );
}

function App() {
  return (
    <BrowserRouter>
      <AppProvider>
        <Routes>
          <Route element={<Layout />}>
            {/* Public routes */}
            <Route
              path="/login"
              element={
                <PublicRoute>
                  <AuthPage key="in" />
                </PublicRoute>
              }
            />

            <Route
              path="/register"
              element={
                <PublicRoute>
                  <AuthPage key="up" signup />
                </PublicRoute>
              }
            />

            {/* Authenticated routes */}
            <Route element={<Guard />}>
              <Route path="/" element={<Matches />} />
              <Route path="/profile" element={<Profile />} />
              <Route path="/match/:id" element={<Match />} />
            </Route>

            {/* Admin-only route */}
            <Route element={<Guard role="admin" />}>
              <Route path="/admin" element={<Admin />} />
            </Route>

            {/* Fallback */}
            <Route path="*" element={<Navigate to="/" replace />} />
          </Route>
        </Routes>
      </AppProvider>
    </BrowserRouter>
  );
}

createRoot(document.getElementById('root')!).render(<App />);
