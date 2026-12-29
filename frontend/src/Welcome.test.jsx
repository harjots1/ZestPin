import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';

import App from './App.jsx';

let signedIn;
let answers;
let sent;

function answer(status, body = {}) {
  return { ok: status < 400, status, json: async () => body };
}

beforeEach(async () => {
  signedIn = false;
  answers = { login: 204, signup: 201 };
  sent = [];
  document.cookie = 'XSRF-TOKEN=test-token';
  vi.stubGlobal('fetch', async (url, options) => {
    if (options?.method === 'POST') sent.push({ url, ...options });
    if (url.endsWith('/me')) {
      return signedIn ? answer(200, { restaurantId: 7, restaurantName: 'Test Restaurant', role: 'OWNER' }) : answer(401);
    }
    if (url.endsWith('/login')) {
      signedIn = answers.login === 204;
      return answer(answers.login);
    }
    if (url.endsWith('/signup')) return answer(answers.signup);
    if (url.endsWith('/logout')) signedIn = false;
    if (!signedIn) return answer(url.endsWith('/logout') ? 204 : 401);
    return answer(200, { sales: 10, expenses: 0, profit: 10, daysWithoutSales: 0, salesLines: [], expenseLines: [], categoryTotals: [] });
  });
  window.history.replaceState(null, '', '/#login');
  render(<App />);
  await screen.findByRole('heading', { name: 'Log in' });
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  window.history.replaceState(null, '', '/');
});

function press(name) {
  fireEvent.click(screen.getByRole('button', { name }));
}

function type(label, value) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
}

function logIn() {
  type('Email', 'owner@example.com');
  type('Password', 'made-up test password');
  press('Log in');
}

it('logs in and out', async () => {
  logIn();
  expect(await screen.findByText('Test Restaurant')).toBeTruthy();
  expect(sent[0].headers['X-XSRF-TOKEN']).toBe('test-token');

  press('Log out');
  expect(await screen.findByText('You’re logged out.')).toBeTruthy();
  expect(screen.getByRole('heading', { name: 'Log in' })).toBeTruthy();
});

it('does not say whether the email or the password was wrong', async () => {
  answers.login = 401;
  logIn();
  expect(await screen.findByText('That email and password don’t match. Check both and try again.')).toBeTruthy();
});

it('creates an account and logs in', async () => {
  press('Create an account');
  type('Restaurant name', 'Test Restaurant');
  type('Email', 'owner@example.com');
  type('Password', 'made-up test password');
  press('Create account');

  expect(await screen.findByText('Test Restaurant')).toBeTruthy();
  expect(sent.map(({ url }) => url)).toEqual(['/api/auth/signup', '/api/auth/login']);
});

it('explains when the email already has an account', async () => {
  answers.signup = 409;
  press('Create an account');
  type('Restaurant name', 'Test Restaurant');
  type('Email', 'owner@example.com');
  type('Password', 'made-up test password');
  press('Create account');
  expect(await screen.findByText(/already has an account/)).toBeTruthy();
});

it('shows the login screen when a session ends', async () => {
  logIn();
  await screen.findByText('Test Restaurant');
  signedIn = false;
  press('Week');
  expect(await screen.findByText('Please log in again.')).toBeTruthy();
});

it('asks people to wait after too many tries', async () => {
  answers.login = 429;
  logIn();
  expect(await screen.findByText('Too many tries. Wait 15 minutes, then try again.')).toBeTruthy();
});
