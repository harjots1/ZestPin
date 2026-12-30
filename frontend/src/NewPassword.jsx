import { useState } from 'react';

import { resetPassword } from './api.js';

const PROBLEMS = {
  400: 'Use a password with 12 to 72 characters.',
  410: 'This link was already used or has expired. Ask for a new one.',
};

// What someone sees after opening the link in a password email.
export default function NewPassword({ token, onChanged, onNewLink }) {
  const [password, setPassword] = useState('');
  const [visible, setVisible] = useState(false);
  const [sending, setSending] = useState(false);
  const [problem, setProblem] = useState(null);

  async function submit(event) {
    event.preventDefault();
    setSending(true);
    setProblem(null);
    try {
      await resetPassword(token, password);
      onChanged();
    } catch (error) {
      setProblem(error);
      setSending(false);
    }
  }

  const expired = problem?.status === 410;

  return (
    <form className="card" onSubmit={submit}>
      <h2 className="title">Choose a new password</h2>
      {!expired && (
        <>
          <label className="field">
            New password
            <input
              type={visible ? 'text' : 'password'}
              required
              minLength={12}
              autoComplete="new-password"
              aria-describedby="password-hint"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
            />
          </label>
          <p id="password-hint" className="hint">
            Use at least 12 characters. A few random words work well.
          </p>
          <button type="button" className="quiet reveal" aria-pressed={visible} onClick={() => setVisible(!visible)}>
            Show password
          </button>
        </>
      )}
      {problem && (
        <p role="alert" className="error">
          {PROBLEMS[problem.status] ?? 'We couldn’t reach ZestPin. Try again in a moment.'}
        </p>
      )}
      {expired ? (
        <button type="button" className="primary wide" onClick={onNewLink}>
          Get a new link
        </button>
      ) : (
        <button type="submit" className="primary wide" disabled={sending}>
          {sending ? 'One moment…' : 'Save new password'}
        </button>
      )}
    </form>
  );
}
