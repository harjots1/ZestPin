import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';

import App from './App.jsx';
import { toDateText } from './format.js';

let requests;

function openAs(role) {
  requests = [];
  const today = toDateText(new Date());
  const lastMonth = toDateText(new Date(new Date().getFullYear(), new Date().getMonth() - 1, 15));
  const answers = {
    '/api/auth/me': { restaurantId: 7, restaurantName: 'Test Restaurant', role },
    '/api/restaurants/7/daily-sales': [
      { id: 1, date: today, total: 500 },
      { id: 2, date: '2020-01-01', total: 999 },
      { id: 4, date: lastMonth, cashSales: 0, cardSales: 300.5, deliverySales: 0, total: 300.5 },
    ],
    '/api/restaurants/7/expenses': [
      { id: 3, date: today, amount: 95.5, category: 'UTILITIES', item: 'Gas', note: null, spreadOverMonth: false },
    ],
  };
  vi.stubGlobal('fetch', async (url, options) => {
    requests.push({ url, method: options?.method, body: options?.body });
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

it('lets staff add only today or yesterday', async () => {
  openAs('STAFF');

  fireEvent.click(await screen.findByRole('button', { name: 'Add sales' }));
  expect(screen.queryByLabelText('Date')).toBeNull();
  const options = [...screen.getByLabelText('Which day?').options];
  expect(options.map(({ text }) => text)).toEqual(['Today', 'Yesterday']);
  fireEvent.change(screen.getByLabelText('Which day?'), { target: { value: options[1].value } });
  fireEvent.change(screen.getByLabelText('Cash'), { target: { value: '40' } });
  fireEvent.click(screen.getByRole('button', { name: 'Save sales' }));

  expect(await screen.findByText('Sales saved.')).toBeTruthy();
  const yesterday = new Date();
  yesterday.setDate(yesterday.getDate() - 1);
  expect(JSON.parse(requests.at(-1).body)).toMatchObject({ date: toDateText(yesterday), cashSales: 40 });
  expect(requests.map(({ url }) => url)).toEqual(['/api/auth/me', '/api/restaurants/7/daily-sales']);
});

it('edits a day of sales and comes back to the same month', async () => {
  openAs('MANAGER');
  await screen.findByText('$500.00');
  fireEvent.click(screen.getByRole('button', { name: 'Earlier' }));
  const month = document.querySelector('.mover strong').textContent;
  fireEvent.click(await screen.findByRole('button', { name: /^Edit/ }));
  expect(screen.getByLabelText('Cash').value).toBe('');
  expect(screen.getByLabelText('Card').value).toBe('300.5');
  fireEvent.change(screen.getByLabelText('Card'), { target: { value: '310' } });
  fireEvent.click(screen.getByRole('button', { name: 'Save changes' }));

  expect(await screen.findByText('Sales updated.')).toBeTruthy();
  const change = requests.find(({ method }) => method === 'PUT');
  expect(change.url).toBe('/api/restaurants/7/daily-sales/4');
  expect(JSON.parse(change.body)).toMatchObject({ cashSales: 0, cardSales: 310, deliverySales: 0 });
  expect(document.querySelector('.mover strong').textContent).toBe(month);
});
