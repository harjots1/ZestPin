import { useEffect, useState } from 'react';

import { cancelInvite, createInvite, getInvites, getPeople, removePerson } from './api.js';
import { INVITE_ROLES, ROLE_LABELS } from './roles.js';

function expiryText(expiresAt) {
  return new Date(expiresAt).toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
}

export default function People({ onBack, onMessage }) {
  const [saved, setSaved] = useState(null);
  const [attempt, setAttempt] = useState(0);
  const [role, setRole] = useState('STAFF');
  const [link, setLink] = useState('');
  const [confirmingId, setConfirmingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let outdated = false;
    Promise.all([getPeople(), getInvites()])
      .then(([people, invites]) => {
        if (!outdated) setSaved({ people, invites });
      })
      .catch(() => {
        if (!outdated) setError('We couldn’t load your people. Go back and try again.');
      });
    return () => {
      outdated = true;
    };
  }, [attempt]);

  // Runs one change, then loads the lists again.
  async function change(action, message) {
    setBusy(true);
    setError('');
    onMessage('');
    try {
      await action();
      onMessage(message);
    } catch (problem) {
      // 404 means it was already gone.
      if (problem.status !== 404) setError('That didn’t work. Try again.');
    }
    setConfirmingId(null);
    setBusy(false);
    setAttempt((count) => count + 1);
  }

  function invite() {
    return change(async () => {
      const { token } = await createInvite(role);
      // Browsers never send the part after # to a server, so the secret stays out of logs.
      setLink(`${window.location.origin}/#invite=${token}`);
    }, '');
  }

  async function copy() {
    try {
      await navigator.clipboard.writeText(link);
      onMessage('Link copied.');
    } catch {
      setError('We couldn’t copy it. Select the link and copy it yourself.');
    }
  }

  return (
    <>
      <button type="button" className="quiet" onClick={onBack}>‹ Back</button>
      {error && <p role="alert" className="error">{error}</p>}

      <section className="card">
        <h2 className="title">Add someone</h2>
        {link ? (
          <>
            <label className="field">
              Send them this link
              <input type="text" readOnly value={link} onFocus={(event) => event.target.select()} />
            </label>
            <p className="hint">
              It works once, for 3 days. Anyone who has it can join, so send it only to them. You won’t see it again.
            </p>
            <div className="actions">
              <button type="button" className="primary" onClick={copy}>Copy link</button>
              <button type="button" onClick={() => setLink('')}>Done</button>
            </div>
          </>
        ) : (
          <>
            <fieldset>
              <legend>What will they do?</legend>
              {INVITE_ROLES.map(({ value, label, hint }) => (
                <label key={value} className="choice">
                  <input type="radio" name="role" checked={role === value} onChange={() => setRole(value)} />
                  <span>
                    {label}
                    <small>{hint}</small>
                  </span>
                </label>
              ))}
            </fieldset>
            <button type="button" className="primary wide" disabled={busy} onClick={invite}>
              Create invite link
            </button>
          </>
        )}
      </section>

      {!saved && !error && <p>Loading…</p>}
      {saved && (
        <section className="card">
          <h2 className="title">People</h2>
          <ul className="lines">
            {saved.people.map((person) => (
              <li key={person.id}>
                <div className="line">
                  <div>
                    <strong>{person.email}</strong>
                    <small>{ROLE_LABELS[person.role]}</small>
                  </div>
                  {person.role !== 'OWNER' && confirmingId !== person.id && (
                    <button
                      type="button"
                      className="quiet"
                      disabled={busy}
                      aria-label={`Remove ${person.email}`}
                      onClick={() => setConfirmingId(person.id)}
                    >
                      Remove
                    </button>
                  )}
                </div>
                {confirmingId === person.id && (
                  <div className="confirm">
                    <p>Remove {person.email}? They’ll be logged out right away. The sales they added stay.</p>
                    <div className="actions">
                      <button
                        type="button"
                        className="danger"
                        disabled={busy}
                        onClick={() => change(() => removePerson(person.id), 'Person removed.')}
                      >
                        Yes, remove them
                      </button>
                      <button type="button" autoFocus disabled={busy} onClick={() => setConfirmingId(null)}>
                        Keep them
                      </button>
                    </div>
                  </div>
                )}
              </li>
            ))}
          </ul>
        </section>
      )}
      {saved?.invites.length > 0 && (
        <section className="card">
          <h2 className="title">Waiting to join</h2>
          <ul className="lines">
            {saved.invites.map((open) => (
              <li key={open.id} className="line">
                <div>
                  <strong>{ROLE_LABELS[open.role]} invite</strong>
                  <small>Works until {expiryText(open.expiresAt)}</small>
                </div>
                <button
                  type="button"
                  className="quiet"
                  disabled={busy}
                  aria-label={`Cancel ${ROLE_LABELS[open.role].toLowerCase()} invite`}
                  onClick={() =>
                    change(async () => {
                      await cancelInvite(open.id);
                      setLink('');
                    }, 'Invite canceled.')
                  }
                >
                  Cancel
                </button>
              </li>
            ))}
          </ul>
        </section>
      )}
    </>
  );
}
