import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';

import App from './App.jsx';
import { toDateText } from './format.js';

let requests;

function openAs(role) {
  requests = [];
  const today = toDateText(new Date());
  const answers = {
    '/api/auth/me': { restaurantId: 7, restaurantName: 'Test Restaurant', role },
    '/api/restaurants/7/daily-sales': [
      { id: 1, date: today, total: 500 },
      { id: 2, date: '2020-01-01', total: 999 },
    ],
    '/api/restaurants/7/expenses': [
      { id: 3, date: today, amount: 95.5, category: 'UTILITIES', item: 'Gas', note: null, spreadOverMonth: false },
    ],
  };
  vi.stubGlobal('fetch', async (url, options) => {
    requests.push({ url, body: options?.body });
    return { ok: true, status: 200, json: async () => answers[url] ?? {} };
  });
  render(<App />);
}

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

it('shows managers this month without profit or staff pay', async () => {
  openAs('MANAGER');

  expect(await screen.findByText('$500.00')).toBeTruthy();
  expect(screen.getByText('Gas')).toBeTruthy();
  expect(screen.queryByText('$999.00')).toBeNull();
  expect(screen.queryByText('Profit')).toBeNull();
  expect(requests.some(({ url }) => url.includes('/profit'))).toBe(false);

  fireEvent.click(screen.getByRole('button', { name: 'Add expense' }));
  expect(screen.queryByRole('option', { name: 'Staff' })).toBeNull();
  expect(screen.getByRole('option', { name: 'Utilities' })).toBeTruthy();
});

it('lets staff add only today’s sales', async () => {
  openAs('STAFF');

  fireEvent.click(await screen.findByRole('button', { name: 'Add today’s sales' }));
  expect(screen.queryByLabelText('Date')).toBeNull();
  fireEvent.change(screen.getByLabelText('Cash'), { target: { value: '40' } });
  fireEvent.click(screen.getByRole('button', { name: 'Save sales' }));

  expect(await screen.findByText('Sales saved.')).toBeTruthy();
  expect(JSON.parse(requests.at(-1).body)).toMatchObject({ date: toDateText(new Date()), cashSales: 40 });
  expect(requests.map(({ url }) => url)).toEqual(['/api/auth/me', '/api/restaurants/7/daily-sales']);
});
