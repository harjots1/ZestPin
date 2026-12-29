import { getRange, PERIODS, periodTitle, shift } from './periods.js';

// The arrows that move to an earlier or later day, week, month or year.
export default function Mover({ period, date, onMove }) {
  const now = new Date();
  const range = getRange(period, date, now);

  return (
    <div className="mover">
      <button type="button" aria-label="Earlier" onClick={() => onMove(shift(period, date, -1, now))}>
        ‹
      </button>
      <p aria-live="polite">
        <strong>{periodTitle(period, range)}</strong>
        {range.isCurrent && <small>{PERIODS.find(({ value }) => value === period).current}</small>}
      </p>
      <button
        type="button"
        aria-label="Later"
        disabled={range.isCurrent}
        onClick={() => onMove(shift(period, date, 1, now))}
      >
        ›
      </button>
    </div>
  );
}
