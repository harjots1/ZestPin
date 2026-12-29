import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';

import App from './App.jsx';

beforeEach(async () => {
  vi.stubGlobal('fetch', async () => ({ ok: false, status: 401, json: async () => ({}) }));
  window.history.replaceState(null, '', '/');
  render(<App />);
  await screen.findByRole('heading', { name: 'Did your restaurant make money today?' });
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  window.history.replaceState(null, '', '/');
});

it('takes a new owner from the front page to sign up', async () => {
  fireEvent.click(screen.getAllByRole('link', { name: 'Get started free' })[0]);
  expect(await screen.findByRole('heading', { name: 'Create your account' })).toBeTruthy();
});

it('goes to log in and back to the front page', async () => {
  fireEvent.click(screen.getByRole('link', { name: 'Log in' }));
  expect(await screen.findByRole('heading', { name: 'Log in' })).toBeTruthy();
  fireEvent.click(screen.getByRole('link', { name: 'ServeOS' }));
  expect(await screen.findByRole('heading', { name: 'Did your restaurant make money today?' })).toBeTruthy();
});
