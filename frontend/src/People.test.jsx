import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';

import App from './App.jsx';

let signedInAs;
let people;
let inviteStatus;
let sent;

beforeEach(() => {
  signedInAs = 'OWNER';
  inviteStatus = 200;
  people = [
    { id: 1, email: 'owner@example.com', role: 'OWNER' },
    { id: 2, email: 'staff@example.com', role: 'STAFF' },
  ];
  sent = [];
  vi.stubGlobal('fetch', async (url, options) => {
    const method = options?.method ?? 'GET';
    const answer = (status, body = {}) => ({ ok: status < 400, status, json: async () => body });
    if (method !== 'GET') sent.push({ method, url, body: options.body });
    if (url === '/api/auth/me') {
      return signedInAs ? answer(200, { restaurantId: 7, restaurantName: 'Test Restaurant', role: signedInAs }) : answer(401);
    }
    if (url === '/api/auth/invite') return answer(inviteStatus, { restaurantName: 'Test Restaurant', role: 'STAFF' });
    if (url === '/api/auth/login') signedInAs = 'STAFF';
    if (url.endsWith('/people')) return answer(200, people);
    if (url.endsWith('/invites')) return answer(200, method === 'POST' ? { token: 'secret-token' } : []);
    if (url.endsWith('/people/2')) people = people.slice(0, 1);
    if (url.includes('/profit')) {
      return answer(200, { sales: 0, expenses: 0, profit: 0, daysWithoutSales: 0, salesLines: [], expenseLines: [], categoryTotals: [] });
    }
    return answer(204);
  });
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  window.history.replaceState(null, '', '/');
});

function press(name) {
  fireEvent.click(screen.getByRole('button', { name }));
}

it('creates an invite link for a manager', async () => {
  render(<App />);
  fireEvent.click(await screen.findByRole('button', { name: 'People' }));
  fireEvent.click(screen.getByLabelText(/^Manager/));
  press('Create invite link');

  expect((await screen.findByLabelText('Send them this link')).value).toMatch(/\/#invite=secret-token$/);
  expect(JSON.parse(sent[0].body)).toEqual({ role: 'MANAGER' });
});

it('removes a person after asking, and never offers to remove the owner', async () => {
  render(<App />);
  fireEvent.click(await screen.findByRole('button', { name: 'People' }));
  fireEvent.click(await screen.findByRole('button', { name: 'Remove staff@example.com' }));
  expect(screen.queryByRole('button', { name: 'Remove owner@example.com' })).toBeNull();
  expect(sent).toEqual([]);
  press('Yes, remove them');

  expect(await screen.findByText('Person removed.')).toBeTruthy();
  await vi.waitFor(() => expect(screen.queryByText('staff@example.com')).toBeNull());
});

it('lets an invited person join and removes the secret from the address', async () => {
  signedInAs = null;
  window.history.replaceState(null, '', '/#invite=secret-token');
  render(<App />);

  expect(await screen.findByText('Join Test Restaurant')).toBeTruthy();
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'new@example.com' } });
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'made-up test password' } });
  press('Join');

  expect(await screen.findByRole('button', { name: 'Add sales' })).toBeTruthy();
  expect(JSON.parse(sent.find(({ url }) => url.endsWith('/join')).body)).toMatchObject({ token: 'secret-token' });
  expect(window.location.hash).toBe('');
});

it('explains when an invite no longer works', async () => {
  signedInAs = null;
  inviteStatus = 410;
  window.history.replaceState(null, '', '/#invite=old');
  render(<App />);

  expect(await screen.findByText(/This invite no longer works/)).toBeTruthy();
  expect(screen.queryByLabelText('Email')).toBeNull();
});
