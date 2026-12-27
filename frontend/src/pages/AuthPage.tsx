
import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link } from 'react-router-dom';

import { useApp } from '../app-context';
import { EP } from '../config';

export default function AuthPage({ signup }: { signup?: boolean }) {
  const { auth, toast } = useApp();

  const [busy, setBusy] = useState(false);

  const submit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    if (busy) return;

    setBusy(true);

    try {
      const formData = new FormData(e.currentTarget);

      const body = {
        ...(signup && {
          name: String(formData.get('name') ?? '').trim(),
        }),
        email: String(formData.get('email') ?? '').trim(),
        password: String(formData.get('password') ?? ''),
      };

      await auth(
        signup ? EP.signup : EP.login,
        body
      );
    } catch (err: unknown) {
      const message =
        err instanceof Error
          ? err.message
          : 'Authentication failed. Please try again.';

      toast(message, 'error');
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="panel auth" onSubmit={submit}>
      <h1>{signup ? 'Create account' : 'Log in'}</h1>

      {signup && (
        <label>
          Name
          <input
            name="name"
            type="text"
            placeholder="Enter your name"
            autoComplete="name"
            required
          />
        </label>
      )}

      <label>
        Email
        <input
          name="email"
          type="email"
          placeholder="Enter your email"
          autoComplete="email"
          required
        />
      </label>

      <label>
        Password
        <input
          name="password"
          type="password"
          placeholder="Enter your password"
          autoComplete={signup ? 'new-password' : 'current-password'}
          minLength={6}
          required
        />
      </label>

      <button type="submit" disabled={busy}>
        {busy
          ? 'Please wait...'
          : signup
            ? 'Sign up'
            : 'Log in'}
      </button>

      <Link to={signup ? '/login' : '/register'}>
        {signup
          ? 'Already have an account? Log in'
          : "Don't have an account? Sign up"}
      </Link>
    </form>
  );
}
