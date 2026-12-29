import { categoryLabel } from './expenses.js';
import { formatMoney, shortDate } from './format.js';

// Turns saved sales and expenses into the lines that EntryList shows.
export function salesEntry({ id, date, total }) {
  return { id, label: shortDate(date), details: [], counted: total, amount: total };
}

// An expense that is split across the month may count only partly.
export function expenseEntry({ id, category, item, note, date, amount, spreadOverMonth, countedAmount = amount }) {
  return {
    id,
    label: item ?? categoryLabel(category),
    details: [
      [item && categoryLabel(category), note, shortDate(date)].filter(Boolean).join(', '),
      ...(spreadOverMonth ? [`${formatMoney(amount)} split across the month`] : []),
    ],
    counted: countedAmount,
    amount,
  };
}
