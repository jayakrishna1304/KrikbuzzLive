import { useApp } from '../app-context';
import { Leaderboard } from '../components/Social';
import { DEMO } from '../config';
export default function Profile() {
  const { user, logout } = useApp();
  const history = JSON.parse(localStorage.getItem(`history:${user.id ?? user.email}`) || '[]');
  return <>
    <div className="panel profile"><span className="avatar" aria-hidden="true">{(user.name || user.email)[0].toUpperCase()}</span>
      <div><h2>{user.name}</h2><p>{user.email}</p><span className="badge">{user.role}</span></div></div>
    <h3>My recent predictions</h3>
    {history.length ? <ul>{history.map((h, i) => <li key={i}>Over {h.o}: picked {h.bucket}, scored {h.runs} runs, +{h.pts}</li>)}</ul> : <p>No results yet. Open a live match and predict an over.</p>}
    <h3>Demo match leaderboard</h3><Leaderboard id={DEMO} />
    <button className="ghost" onClick={logout}>Log out</button>
  </>;
}
