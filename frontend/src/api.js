// The signed-in person's restaurant. The backend checks it too, so changing it here opens nothing.
let restaurantId = null;
let signedOut = () => {};

// Lets App.jsx show the login screen when a session ends.
export function onSignedOut(callback) {
  signedOut = callback;
}

// The backend puts a secret token in this cookie. Sending it back proves the request came from our own page.
function csrfToken() {
  return document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)?.[1] ?? '';
}

async function send(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: { ...options.headers, 'X-XSRF-TOKEN': csrfToken() },
  });
  if (!response.ok) {
    const error = new Error(`Request failed with status ${response.status}`);
    error.status = response.status;
    throw error;
  }
  return response;
}

export async function getMe() {
  const me = await (await send('/api/auth/me')).json();
  restaurantId = me.restaurantId;
  return me;
}

export async function logIn(email, password) {
  await send('/api/auth/login', { method: 'POST', body: new URLSearchParams({ email, password }) });
  return getMe();
}

function postAuth(path, body) {
  return send(`/api/auth/${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
}

export function signUp(account) {
  return postAuth('signup', account);
}

export async function getInvite(token) {
  return (await postAuth('invite', { token })).json();
}

export function join(account) {
  return postAuth('join', account);
}

export function askForReset(email) {
  return postAuth('forgot', { email });
}

export function resetPassword(token, password) {
  return postAuth('reset', { token, password });
}

export async function logOut() {
  await send('/api/auth/logout', { method: 'POST' });
  restaurantId = null;
  // Logging out clears the CSRF token too. This fetches a new one for the next login, and 401 is expected.
  await getMe().catch(() => {});
}

async function request(path, options) {
  try {
    const response = await send(`/api/restaurants/${restaurantId}${path}`, options);
    // 204 means "done, nothing to send back"
    return response.status === 204 ? null : await response.json();
  } catch (error) {
    if (error.status === 401) signedOut();
    throw error;
  }
}

function sendJson(method, path, body) {
  return request(path, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
}

export function getProfit(period, date) {
  return request(`/profit?period=${period}&date=${date}`);
}

export function getMonths(date) {
  return request(`/profit/months?date=${date}`);
}

export function getExpenses() {
  return request('/expenses');
}

export function addExpense(expense) {
  return sendJson('POST', '/expenses', expense);
}

export function deleteExpense(id) {
  return request(`/expenses/${id}`, { method: 'DELETE' });
}

export function getDailySales() {
  return request('/daily-sales');
}

export function addDailySales(sales) {
  return sendJson('POST', '/daily-sales', sales);
}

export function changeDailySales(id, sales) {
  return sendJson('PUT', `/daily-sales/${id}`, sales);
}

export function deleteDailySales(id) {
  return request(`/daily-sales/${id}`, { method: 'DELETE' });
}

export function getPeople() {
  return request('/people');
}

export function removePerson(id) {
  return request(`/people/${id}`, { method: 'DELETE' });
}

export function getInvites() {
  return request('/invites');
}

export function createInvite(role) {
  return sendJson('POST', '/invites', { role });
}

export function cancelInvite(id) {
  return request(`/invites/${id}`, { method: 'DELETE' });
}

// Newest first, 50 at a time. Pass the last id you have to get older entries.
export function getHistory(beforeId) {
  return request(beforeId ? `/history?before=${beforeId}` : '/history');
}
