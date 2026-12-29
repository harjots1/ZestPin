import { useEffect, useState } from 'react';

import AddExpense from './AddExpense.jsx';
import AddSales from './AddSales.jsx';
import { getMe, logOut, onSignedOut } from './api.js';
import Home from './Home.jsx';
import Welcome from './Welcome.jsx';

export default function App() {
  // undefined means "still checking", and null means nobody is signed in.
  const [user, setUser] = useState(undefined);
  const [screen, setScreen] = useState('home');
  const [message, setMessage] = useState('');

  useEffect(() => {
    onSignedOut(() => {
      setUser(null);
      setMessage('Please log in again.');
    });
    getMe()
      .then(setUser)
      .catch(() => setUser(null));
  }, []);

  function open(name) {
    setMessage('');
    setScreen(name);
  }

  function goHome(text = '') {
    setMessage(text);
    setScreen('home');
  }

  function signedIn(account) {
    setUser(account);
    goHome();
  }

  async function leave() {
    try {
      await logOut();
      setUser(null);
      setMessage('You’re logged out.');
    } catch {
      setMessage('We couldn’t log you out. Try again.');
    }
  }

  return (
    <main className="page">
      <header className="top">
        <div>
          <h1 className="brand">ServeOS</h1>
          {user && <p className="hint">{user.restaurantName}</p>}
        </div>
        {user && (
          <button type="button" className="quiet" onClick={leave}>
            Log out
          </button>
        )}
      </header>
      <p role="status" className="saved">{message}</p>

      {user === undefined && <p>Loading…</p>}
      {user === null && <Welcome onSignedIn={signedIn} />}
      {user && screen === 'home' && (
        <Home onAddSales={() => open('sales')} onAddExpense={() => open('expense')} onMessage={setMessage} />
      )}
      {user && screen === 'sales' && <AddSales onSaved={goHome} onCancel={() => goHome()} />}
      {user && screen === 'expense' && <AddExpense onSaved={goHome} onCancel={() => goHome()} />}
    </main>
  );
}
