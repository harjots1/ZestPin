import { useEffect, useState } from 'react';

import { getHistory } from './api.js';
import { describe } from './history.js';
import { ROLE_LABELS } from './roles.js';

const PAGE_SIZE = 50;

function timeText(happenedAt) {
  return new Date(happenedAt).toLocaleString('en-US', {
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

// Shows the owner who added, changed or removed each sale and expense.
export default function History({ myEmail }) {
  const [entries, setEntries] = useState([]);
  const [hasOlder, setHasOlder] = useState(false);
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);

  async function load(beforeId) {
    setLoading(true);
    setFailed(false);
    try {
      const page = await getHistory(beforeId);
      setEntries((shown) => (beforeId ? [...shown, ...page] : page));
      setHasOlder(page.length === PAGE_SIZE);
    } catch {
      setFailed(true);
    }
    setLoading(false);
  }

  useEffect(() => {
    load();
  }, []);

  return (
    <section className="card">
      <h2 className="title">History</h2>
      <p className="hint">Every sale and expense that was added, changed or removed. Nobody can edit this list.</p>

      <ul className="lines">
        {entries.map((entry) => {
          const { title, details } = describe(entry);
          const who = entry.actorEmail === myEmail ? 'You' : `${entry.actorEmail} (${ROLE_LABELS[entry.actorRole]})`;
          return (
            <li key={entry.id} className="event">
              <strong className={entry.action === 'REMOVED' ? 'loss' : undefined}>{title}</strong>
              {details.map((detail) => (
                <span key={detail}>{detail}</span>
              ))}
              <small>
                {who}, {timeText(entry.happenedAt)}
              </small>
            </li>
          );
        })}
      </ul>

      {loading && <p>Loading…</p>}
      {!loading && !failed && entries.length === 0 && <p>Nothing yet. New changes will show up here.</p>}
      {failed && <p role="alert" className="error">We couldn’t load the history.</p>}
      {!loading && (failed || hasOlder) && (
        <button type="button" className="wide" onClick={() => load(entries.at(-1)?.id)}>
          {failed ? 'Try again' : 'Show older'}
        </button>
      )}
    </section>
  );
}
