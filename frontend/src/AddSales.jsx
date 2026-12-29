import { useState } from 'react';

import { addDailySales, changeDailySales } from './api.js';
import { formatMoney, parseMoney, toDateText } from './format.js';
import MoneyInput from './MoneyInput.jsx';

// An empty box means there were no sales of that kind.
function amountOrZero(text) {
  return text.trim() === '' ? 0 : parseMoney(text);
}

function boxText(amount) {
  return amount ? String(amount) : '';
}

// Pass "sales" to edit a saved day. Staff get onlyRecent: today or yesterday. The backend checks that too.
export default function AddSales({ sales = null, onlyRecent = false, onSaved, onCancel }) {
  const now = new Date();
  const today = toDateText(now);
  const yesterday = toDateText(new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1));

  const [date, setDate] = useState(sales?.date ?? today);
  const [cash, setCash] = useState(boxText(sales?.cashSales));
  const [card, setCard] = useState(boxText(sales?.cardSales));
  const [delivery, setDelivery] = useState(boxText(sales?.deliverySales));
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const amounts = [cash, card, delivery].map(amountOrZero);
  const valid = !amounts.includes(null);
  const total = valid ? amounts[0] + amounts[1] + amounts[2] : null;

  async function save(event) {
    event.preventDefault();
    if (!valid) {
      setError('Enter amounts as numbers, such as 850 or 850.50.');
      return;
    }
    if ([cash, card, delivery].every((text) => text.trim() === '')) {
      setError('Enter at least one amount. If you were closed, you don’t need to add sales.');
      return;
    }

    const entry = { date, cashSales: amounts[0], cardSales: amounts[1], deliverySales: amounts[2] };
    setSaving(true);
    setError('');
    try {
      await (sales ? changeDailySales(sales.id, entry) : addDailySales(entry));
      onSaved(sales ? 'Sales updated.' : 'Sales saved.');
    } catch (problem) {
      setError(
        problem.status === 409
          ? 'Sales for this day were already added.'
          : 'We couldn’t save your sales. Your numbers are still here, so try again.',
      );
      setSaving(false);
    }
  }

  return (
    <form className="card" onSubmit={save}>
      <h2 className="title">{sales ? 'Edit sales' : 'Add sales'}</h2>
      <p className="hint">Leave out sales tax and tips.</p>

      {onlyRecent ? (
        <label className="field">
          Which day?
          <select value={date} onChange={(event) => setDate(event.target.value)}>
            <option value={today}>Today</option>
            <option value={yesterday}>Yesterday</option>
          </select>
        </label>
      ) : (
        <label className="field">
          Date
          <input type="date" required max={today} value={date} onChange={(event) => setDate(event.target.value)} />
        </label>
      )}
      <MoneyInput label="Cash" value={cash} onChange={setCash} />
      <MoneyInput label="Card" value={card} onChange={setCard} />
      <MoneyInput label="Delivery apps" value={delivery} onChange={setDelivery} />

      <p className="total">
        Total <strong>{total === null ? '—' : formatMoney(total)}</strong>
      </p>

      {error && <p role="alert" className="error">{error}</p>}
      <div className="actions">
        <button type="submit" className="primary" disabled={saving}>
          {saving ? 'Saving…' : sales ? 'Save changes' : 'Save sales'}
        </button>
        <button type="button" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  );
}
