import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';

import App from './App.jsx';

let resetStatus;
let sent;

beforeEach(() => {
  resetStatus = 204;
  sent = [];
  vi.stubGlobal('fetch', async (url, options) => {
    if (options?.method === 'POST') sent.push({ url, body: JSON.parse(options.body) });
    const status = url.endsWith('/me') ? 401 : url.endsWith('/reset') ? resetStatus : 204;
    return { ok: status < 400, status, json: async () => ({}) };
  });
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  window.history.replaceState(null, '', '/');
});

async function open(address, heading) {
  window.history.replaceState(null, '', `/${address}`);
  render(<App />);
  await screen.findByRole('heading', { name: heading });
}

function press(name) {
  fireEvent.click(screen.getByRole('button', { name }));
}

it('sends a link without saying whether the account exists', async () => {
  await open('#login', 'Log in');
  press('Forgot your password?');
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'owner@example.com' } });
  press('Email me a link');

  expect(await screen.findByText(/^If owner@example.com has a ZestPin account/)).toBeTruthy();
  expect(sent).toEqual([{ url: '/api/auth/forgot', body: { email: 'owner@example.com' } }]);
  press('Back to log in');
  expect(screen.getByRole('heading', { name: 'Log in' })).toBeTruthy();
});

it('saves a new password and removes the secret from the address', async () => {
  await open('#reset=made-up-token', 'Choose a new password');
  fireEvent.change(screen.getByLabelText('New password'), { target: { value: 'another made-up password' } });
  press('Save new password');

  expect(await screen.findByText('Your password was changed. Log in with the new one.')).toBeTruthy();
  expect(screen.getByRole('heading', { name: 'Log in' })).toBeTruthy();
  expect(window.location.hash).toBe('#login');
  expect(sent).toEqual([{ url: '/api/auth/reset', body: { token: 'made-up-token', password: 'another made-up password' } }]);
});

it('offers a new link when the old one no longer works', async () => {
  resetStatus = 410;
  await open('#reset=made-up-token', 'Choose a new password');
  fireEvent.change(screen.getByLabelText('New password'), { target: { value: 'another made-up password' } });
  press('Save new password');

  expect(await screen.findByText(/already used or has expired/)).toBeTruthy();
  press('Get a new link');
  expect(screen.getByRole('heading', { name: 'Forgot your password?' })).toBeTruthy();
});
