import { useState } from 'react';

import { logIn, signUp } from './api.js';

const PROBLEMS = {
  400: 'Check your email, and use a password with 12 to 72 characters.',
  401: 'That email and password don’t match. Check both and try again.',
  409: 'This email already has an account. Log in instead.',
  429: 'Too many tries. Wait 15 minutes, then try again.',
};

export default function Welcome({ onSignedIn }) {
  const [isNew, setIsNew] = useState(false);
  const [restaurantName, setRestaurantName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  async function submit(event) {
    event.preventDefault();
    setSending(true);
    setError('');
    try {
      if (isNew) await signUp({ restaurantName, email, password });
      onSignedIn(await logIn(email, password));
    } catch (problem) {
      setError(PROBLEMS[problem.status] ?? 'We couldn’t reach ServeOS. Try again in a moment.');
      setSending(false);
    }
  }

  function switchForm() {
    setIsNew(!isNew);
    setError('');
  }

  return (
    <form className="card" onSubmit={submit}>
      <h2 className="title">{isNew ? 'Create your account' : 'Log in'}</h2>

      {isNew && (
        <label className="field">
          Restaurant name
          <input
            type="text"
            required
            maxLength={120}
            autoComplete="organization"
            value={restaurantName}
            onChange={(event) => setRestaurantName(event.target.value)}
          />
        </label>
      )}
      <label className="field">
        Email
        <input
          type="email"
          required
          maxLength={254}
          autoComplete="username"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
        />
      </label>
      <label className="field">
        Password
        <input
          type="password"
          required
          minLength={isNew ? 12 : undefined}
          autoComplete={isNew ? 'new-password' : 'current-password'}
          aria-describedby={isNew ? 'password-hint' : undefined}
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
      </label>
      {isNew && (
        <p id="password-hint" className="hint">
          Use at least 12 characters. A few random words work well.
        </p>
      )}

      {error && <p role="alert" className="error">{error}</p>}
      <button type="submit" className="primary wide" disabled={sending}>
        {sending ? 'One moment…' : isNew ? 'Create account' : 'Log in'}
      </button>
      <button type="button" className="wide" onClick={switchForm}>
        {isNew ? 'I already have an account' : 'Create an account'}
      </button>
    </form>
  );
}
