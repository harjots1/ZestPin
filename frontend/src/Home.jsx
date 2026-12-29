import { useEffect, useState } from 'react';

import { deleteDailySales, deleteExpense, getMonths, getProfit } from './api.js';
import CategoryTotals from './CategoryTotals.jsx';
import EntryList from './EntryList.jsx';
import { expenseEntry, salesEntry } from './entries.js';
import { formatMoney, profitMessage, toDateText } from './format.js';
import MonthList from './MonthList.jsx';
import Mover from './Mover.jsx';
import { getRange, PERIODS, shift } from './periods.js';

// App.jsx remembers the view, so you come back to the same month after editing. A null date means today.
export default function Home({ view, onView, onAddSales, onEditSales, onAddExpense, onMessage }) {
  // State is what the screen remembers. Changing it makes React redraw the screen.
  const [result, setResult] = useState(null);
  const [failed, setFailed] = useState(false);
  const [attempt, setAttempt] = useState(0);

  const now = new Date();
  const { period } = view;
  const date = view.date ?? now;
  const range = getRange(period, date, now);
  const lastDay = toDateText(range.end);

  // Ask the backend again when the period or date changes, something is removed or someone tries again.
  useEffect(() => {
    let outdated = false;
    setResult(null);
    setFailed(false);

    Promise.all([getProfit(period, lastDay), period === 'YEAR' ? getMonths(lastDay) : null])
      .then(([summary, months]) => {
        if (!outdated) setResult({ summary, months });
      })
      .catch(() => {
        if (!outdated) setFailed(true);
      });

    // Ignore a slow answer if the person has already moved on.
    return () => {
      outdated = true;
    };
  }, [period, lastDay, attempt]);

  function reload(message) {
    onMessage(message);
    setAttempt(attempt + 1);
  }

  function show(newPeriod, newDate) {
    onView({ period: newPeriod, date: getRange(newPeriod, newDate, now).isCurrent ? null : newDate });
  }

  function openMonth(month) {
    show('MONTH', shift('MONTH', new Date(range.start.getFullYear(), month - 1, 1), 0, now));
  }

  const summary = result?.summary;

  return (
    <>
      <div className="periods" role="group" aria-label="Choose a period">
        {PERIODS.map(({ value, label }) => (
          <button key={value} type="button" aria-pressed={period === value} onClick={() => onView({ ...view, period: value })}>
            {label}
          </button>
        ))}
      </div>

      <Mover period={period} date={date} onMove={(newDate) => show(period, newDate)} />

      <section className="card result" aria-live="polite">
        {failed && (
          <>
            <p>We couldn’t load your profit. Check that ServeOS is running, then try again.</p>
            <button type="button" className="retry" onClick={() => setAttempt(attempt + 1)}>
              Try again
            </button>
          </>
        )}
        {!failed && !summary && <p>Loading…</p>}
        {summary && <Profit summary={summary} period={period} />}
      </section>

      <div className="actions">
        <button type="button" className="primary" onClick={onAddSales}>Add sales</button>
        <button type="button" onClick={onAddExpense}>Add expense</button>
      </div>

      {summary?.categoryTotals.length > 0 && <CategoryTotals totals={summary.categoryTotals} />}
      {result?.months && <MonthList months={result.months} onOpen={openMonth} />}

      {summary && period !== 'YEAR' && (
        <>
          {summary.salesLines.length > 0 && (
            <EntryList
              title="Your sales"
              entries={summary.salesLines.map(salesEntry)}
              onEdit={(id) => onEditSales(summary.salesLines.find((line) => line.id === id))}
              onDelete={deleteDailySales}
              onRemoved={() => reload('Sales removed.')}
            />
          )}
          {summary.expenseLines.length > 0 && (
            <EntryList
              title="Your expenses"
              entries={summary.expenseLines.map(expenseEntry)}
              onDelete={deleteExpense}
              onRemoved={() => reload('Expense removed.')}
            />
          )}
        </>
      )}
    </>
  );
}

function Profit({ summary, period }) {
  const { sales, expenses, profit, daysWithoutSales } = summary;

  if (sales === 0 && expenses === 0) {
    return <p>No sales or expenses have been added for this period yet.</p>;
  }

  return (
    <>
      <h2>Profit</h2>
      <p className={profit < 0 ? 'profit loss' : 'profit'}>{formatMoney(profit)}</p>
      <p className="message">{profitMessage(profit)}</p>
      {/* The year view lists each month instead, so a new restaurant isn't told it missed 300 days. */}
      {daysWithoutSales > 0 && period !== 'YEAR' && (
        <p className="warning">
          {period === 'DAY'
            ? 'You haven’t entered sales for this day yet.'
            : `Sales are missing for ${daysWithoutSales} ${daysWithoutSales === 1 ? 'day' : 'days'}. If you were open, your real profit is higher than this.`}
        </p>
      )}

      <dl>
        <div>
          <dt>Sales</dt>
          <dd>{formatMoney(sales)}</dd>
        </div>
        <div>
          <dt>Expenses</dt>
          <dd>{formatMoney(expenses)}</dd>
        </div>
      </dl>

      <p className="note">This is an estimate, not tax accounting. Some costs, such as rent, are split across the month.</p>
    </>
  );
}
