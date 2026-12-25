import { createRoot } from 'react-dom/client';
import { BrowserRouter, Routes, Route, Navigate, Outlet, NavLink } from 'react-router-dom';
import { AppProvider, useApp } from './app-context';
import AuthPage from './pages/AuthPage';
import Matches from './pages/Matches';
import Match from './pages/Match';
import Profile from './pages/Profile';
import Admin from './pages/Admin';
import './styles.css';
function Guard({ role }: { role?: 'admin' | 'fan' }) {
  const { user } = useApp();
  if (!user) return <Navigate to="/login" replace />;
  if (role && user.role !== role) return <Navigate to="/" replace />;
  return <Outlet />;
}
function Layout() {
  const { user, logout } = useApp();
  return <div className={user ? 'shell' : ''}>
    {user && <nav className="side"><b className="logo">Krikbuzz Live</b>
      <NavLink to="/" end>🏠 Home</NavLink><NavLink to="/profile">👤 Profile</NavLink>
      {user.role === 'admin' && <NavLink to="/admin">⚙️ Admin</NavLink>}<button className="ghost" onClick={logout}>Log out</button></nav>}
    <main><Outlet /></main></div>;
}
const Public = ({ children }: { children: JSX.Element }) => useApp().user ? <Navigate to="/" replace /> : children;
createRoot(document.getElementById('root')!).render(
  <BrowserRouter><AppProvider><Routes><Route element={<Layout />}>
    <Route path="/login" element={<Public><AuthPage key="in" /></Public>} />
    <Route path="/register" element={<Public><AuthPage key="up" signup /></Public>} />
    <Route element={<Guard />}><Route path="/" element={<Matches />} /><Route path="/profile" element={<Profile />} /><Route path="/match/:id" element={<Match />} /></Route>
    <Route element={<Guard role="admin" />}><Route path="/admin" element={<Admin />} /></Route>
    <Route path="*" element={<Navigate to="/" replace />} />
  </Route></Routes></AppProvider></BrowserRouter>
);
