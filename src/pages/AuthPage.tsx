import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useApp } from '../app-context';
import { EP } from '../config';
export default function AuthPage({ signup }: { signup?: boolean }) {
  const { auth, toast } = useApp();
  const [busy, setBusy] = useState(false);
  const submit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault(); setBusy(true);
    try { await auth(signup ? EP.signup : EP.login, Object.fromEntries(new FormData(e.currentTarget))); }
    catch (err) { toast(err.message); setBusy(false); }
  };
  return <form className="panel auth" onSubmit={submit}>
    <h1>{signup ? 'Create account' : 'Log in'}</h1>
    {signup && <label>Name<input name="name" required /></label>}
    <label>Email<input name="email" type="email" required /></label>
    <label>Password<input name="password" type="password" minLength={6} required /></label>
    <button disabled={busy}>{busy ? 'Please wait' : signup ? 'Sign up' : 'Log in'}</button>
    <Link to={signup ? '/login' : '/register'}>{signup ? 'I already have an account' : 'Create an account'}</Link>
  </form>;
}
