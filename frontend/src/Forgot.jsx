import { useState } from 'react';

import { askForReset } from './api.js';

// Asks for an email address and sends a link for choosing a new password.
export default function Forgot({ onBack }) {
  const [email, setEmail] = useState('');
  const [sentTo, setSentTo] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  async function submit(event) {
    event.preventDefault();
    setSending(true);
    setError('');
    try {
      await askForReset(email);
      setSentTo(email);
    } catch (problem) {
      setError(
        problem.status === 400
          ? 'Check your email address and try again.'
          : 'We couldn’t reach ZestPin. Try again in a moment.',
      );
    }
    setSending(false);
  }

  if (sentTo) {
    return (
      <section className="card">
        <h2 className="title">Check your email</h2>
        {/* We never say whether an account exists, because that would tell strangers who uses ZestPin. */}
        <p role="status">If {sentTo} has a ZestPin account, we sent it a link. The link works for 30 minutes.</p>
        <p className="hint">Nothing there after a few minutes? Look in your spam folder and check the spelling above.</p>
        <button type="button" className="wide" onClick={() => setSentTo('')}>
          Use a different email
        </button>
        <button type="button" className="wide" onClick={onBack}>
          Back to log in
        </button>
      </section>
    );
  }

  return (
    <form className="card" onSubmit={submit}>
      <h2 className="title">Forgot your password?</h2>
      <p className="hint">Enter the email you log in with. We’ll send you a link to choose a new password.</p>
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
      {error && <p role="alert" className="error">{error}</p>}
      <button type="submit" className="primary wide" disabled={sending}>
        {sending ? 'One moment…' : 'Email me a link'}
      </button>
      <button type="button" className="wide" onClick={onBack}>
        Back to log in
      </button>
    </form>
  );
}
