import { useEffect, useState } from 'react';

import { deleteDailySales, deleteExpense, getDailySales, getExpenses } from './api.js';
import { expenseEntry, salesEntry } from './entries.js';
import EntryList from './EntryList.jsx';
import { toDateText } from './format.js';
import Mover from './Mover.jsx';
import { getRange } from './periods.js';

// Managers see and fix one month of entries. Profit and staff pay stay with the owner.
export default function ManagerHome({ view, onView, onAddSales, onEditSales, onAddExpense, onMessage }) {
  const now = new Date();
  const date = view.date ?? now;
  const [saved, setSaved] = useState(null);
  const [failed, setFailed] = useState(false);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let outdated = false;
    setSaved(null);
    setFailed(false);
    Promise.all([getDailySales(), getExpenses()])
      .then(([sales, expenses]) => {
        if (!outdated) setSaved({ sales, expenses });
      })
      .catch(() => {
        if (!outdated) setFailed(true);
      });
    return () => {
      outdated = true;
    };
  }, [attempt]);

  function reload(message) {
    onMessage(message);
    setAttempt(attempt + 1);
  }

  // Dates look like 2026-12-29, so the first 7 characters are the month.
  const month = toDateText(date).slice(0, 7);
  const inMonth = (entry) => entry.date.startsWith(month);
  const sales = saved?.sales.filter(inMonth) ?? [];
  const expenses = saved?.expenses.filter(inMonth) ?? [];

  return (
    <>
      <div className="actions">
        <button type="button" className="primary" onClick={onAddSales}>Add sales</button>
        <button type="button" onClick={onAddExpense}>Add expense</button>
      </div>
      <Mover period="MONTH" date={date} onMove={(newDate) => onView({ ...view, date: getRange('MONTH', newDate, now).isCurrent ? null : newDate })} />

      {failed && (
        <section className="card">
          <p>We couldn’t load your entries. Try again in a moment.</p>
          <button type="button" className="retry" onClick={() => setAttempt(attempt + 1)}>Try again</button>
        </section>
      )}
      {!failed && !saved && <p>Loading…</p>}
      {saved && sales.length === 0 && expenses.length === 0 && (
        <section className="card result">
          <p>No sales or expenses have been added for this month yet.</p>
        </section>
      )}
      {sales.length > 0 && (
        <EntryList
          title="Sales"
          entries={sales.map(salesEntry)}
          onEdit={(id) => onEditSales(sales.find((entry) => entry.id === id))}
          onDelete={deleteDailySales}
          onRemoved={() => reload('Sales removed.')}
        />
      )}
      {expenses.length > 0 && (
        <EntryList
          title="Expenses"
          entries={expenses.map(expenseEntry)}
          onDelete={deleteExpense}
          onRemoved={() => reload('Expense removed.')}
        />
      )}
    </>
  );
}
