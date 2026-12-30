import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';

import App from './App.jsx';
import { describe as explain } from './history.js';

const before = { date: '2026-12-28', cashSales: 400, cardSales: 805, deliverySales: 0, total: 1205 };

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

it('explains exactly what changed in a day of sales', () => {
  const after = { ...before, cardSales: 850, total: 1250 };
  expect(explain({ subject: 'SALES', action: 'CHANGED', oldValues: before, newValues: after })).toEqual({
    title: 'Sales changed',
    details: ['Card was $805.00, now $850.00', 'For Dec 28, 2026'],
  });
  // The total stays the same here, so only the parts show it.
  const moved = { ...before, cashSales: 300, cardSales: 905, date: '2026-12-27' };
  expect(explain({ subject: 'SALES', action: 'CHANGED', oldValues: before, newValues: moved }).details).toEqual([
    'Cash was $400.00, now $300.00',
    'Card was $805.00, now $905.00',
    'Moved from Dec 28, 2026 to Dec 27, 2026',
  ]);
});

it('names a removed expense', () => {
  const oldValues = { date: '2026-12-01', amount: 95.5, category: 'UTILITIES', item: 'Gas' };
  expect(explain({ subject: 'EXPENSE', action: 'REMOVED', oldValues, newValues: null })).toEqual({
    title: 'Gas expense removed',
    details: ['$95.50 for Dec 1, 2026'],
  });
  expect(explain({ subject: 'EXPENSE', action: 'ADDED', oldValues: null, newValues: { ...oldValues, item: null } }).title).toBe(
    'Utilities expense added',
  );
});

it('shows the owner who did what, and loads older entries', async () => {
  const entry = (id, actorEmail, actorRole) => ({
    id, actorEmail, actorRole, subject: 'SALES', action: 'ADDED', oldValues: null, newValues: before, happenedAt: '2026-12-29T02:00:00Z',
  });
  const urls = [];
  vi.stubGlobal('fetch', async (url) => {
    urls.push(url);
    const body = url.endsWith('/me')
      ? { email: 'owner@example.com', restaurantId: 7, restaurantName: 'Test Restaurant', role: 'OWNER' }
      : url.endsWith('/history')
        ? Array.from({ length: 50 }, (_, i) => entry(100 - i, 'owner@example.com', 'OWNER'))
        : url.includes('/history?')
          ? [entry(50, 'sam@example.com', 'STAFF')]
          : { sales: 0, expenses: 0, profit: 0, daysWithoutSales: 0, salesLines: [], expenseLines: [], categoryTotals: [] };
    return { ok: true, status: 200, json: async () => body };
  });
  render(<App />);

  fireEvent.click(await screen.findByRole('button', { name: 'History' }));
  expect(await screen.findAllByText(/^You, /)).toHaveLength(50);
  fireEvent.click(screen.getByRole('button', { name: 'Show older' }));
  expect(await screen.findByText(/^sam@example.com \(Staff\), /)).toBeTruthy();
  expect(urls.at(-1)).toMatch(/history\?before=51$/);
  expect(screen.queryByRole('button', { name: 'Show older' })).toBeNull();

  // The menu steps aside while a form is open.
  fireEvent.click(screen.getByRole('button', { name: 'Home' }));
  fireEvent.click(await screen.findByRole('button', { name: 'Add sales' }));
  expect(screen.queryByRole('navigation')).toBeNull();
});
