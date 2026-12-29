import { useEffect, useState } from 'react';

import AccountFields from './AccountFields.jsx';
import { getInvite, join, logIn } from './api.js';
import { ROLE_LABELS } from './roles.js';

const PROBLEMS = {
  400: 'Check your email, and use a password with 12 to 72 characters.',
  409: 'This email already has an account. Use a different email.',
  410: 'This invite no longer works. Ask the owner for a new link.',
};

function explain(problem) {
  return PROBLEMS[problem.status] ?? 'We couldn’t reach ServeOS. Try again in a moment.';
}

// What someone sees after opening an invite link.
export default function Join({ token, onSignedIn, onCancel }) {
  const [invite, setInvite] = useState(null);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let outdated = false;
    setInvite(null);
    setError('');
    getInvite(token)
      .then((details) => {
        if (!outdated) setInvite(details);
      })
      .catch((problem) => {
        if (!outdated) setError(explain(problem));
      });
    return () => {
      outdated = true;
    };
  }, [token]);

  async function submit(event) {
    event.preventDefault();
    setSending(true);
    setError('');
    try {
      await join({ token, email, password });
      onSignedIn(await logIn(email, password));
    } catch (problem) {
      setError(explain(problem));
      setSending(false);
    }
  }

  return (
    <form className="card" onSubmit={submit}>
      <h2 className="title">{invite ? `Join ${invite.restaurantName}` : 'Your invite'}</h2>
      {!invite && !error && <p>Loading…</p>}
      {invite && (
        <>
          <p className="hint">You’ll join as {ROLE_LABELS[invite.role].toLowerCase()}. Choose your own password.</p>
          <AccountFields isNew email={email} onEmail={setEmail} password={password} onPassword={setPassword} />
        </>
      )}
      {error && <p role="alert" className="error">{error}</p>}
      {invite && (
        <button type="submit" className="primary wide" disabled={sending}>
          {sending ? 'One moment…' : 'Join'}
        </button>
      )}
      <button type="button" className="wide" onClick={onCancel}>
        Go to ServeOS
      </button>
    </form>
  );
}
