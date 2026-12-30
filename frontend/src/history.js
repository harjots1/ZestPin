import { categoryLabel } from './expenses.js';
import { formatMoney } from './format.js';

const VERBS = { ADDED: 'added', CHANGED: 'changed', REMOVED: 'removed' };

const SALES_PARTS = [
  ['cashSales', 'Cash'],
  ['cardSales', 'Card'],
  ['deliverySales', 'Delivery apps'],
];

// "2026-12-28" becomes "Dec 28, 2026"
function fullDate(dateText) {
  const [year, month, day] = dateText.split('-').map(Number);
  return new Date(year, month - 1, day).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
}

// Turns one saved history entry into the words on the screen.
export function describe({ subject, action, oldValues, newValues }) {
  const values = newValues ?? oldValues;

  if (subject === 'EXPENSE') {
    return {
      title: `${values.item ?? categoryLabel(values.category)} expense ${VERBS[action]}`,
      details: [`${formatMoney(values.amount)} for ${fullDate(values.date)}`],
    };
  }

  const title = `Sales ${VERBS[action]}`;
  if (action !== 'CHANGED') {
    return { title, details: [`${formatMoney(values.total)} for ${fullDate(values.date)}`] };
  }
  const details = SALES_PARTS.filter(([part]) => oldValues[part] !== newValues[part]).map(
    ([part, label]) => `${label} was ${formatMoney(oldValues[part])}, now ${formatMoney(newValues[part])}`,
  );
  if (oldValues.date !== newValues.date) {
    details.push(`Moved from ${fullDate(oldValues.date)} to ${fullDate(newValues.date)}`);
  } else {
    details.push(`For ${fullDate(newValues.date)}`);
  }
  return { title, details };
}
