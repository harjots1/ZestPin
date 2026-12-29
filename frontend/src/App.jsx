import { useEffect, useState } from 'react';

import AddExpense from './AddExpense.jsx';
import AddSales from './AddSales.jsx';
import { getMe, logOut, onSignedOut } from './api.js';
import Home from './Home.jsx';
import ManagerHome from './ManagerHome.jsx';
import Welcome from './Welcome.jsx';

const TODAY = { period: 'DAY', date: null };

export default function App() {
  // undefined means "still checking", and null means nobody is signed in.
  const [user, setUser] = useState(undefined);
  const [screen, setScreen] = useState('home');
  const [view, setView] = useState(TODAY);
  const [editedSales, setEditedSales] = useState(null);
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
    setView(TODAY);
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

  // These only choose what to show. The backend decides what each role can really do.
  const isOwner = user?.role === 'OWNER';
  const isManager = user?.role === 'MANAGER';
  function openSales(sales) {
    setEditedSales(sales);
    open('sales');
  }

  const actions = {
    view,
    onView: setView,
    onAddSales: () => openSales(null),
    onEditSales: openSales,
    onAddExpense: () => open('expense'),
    onMessage: setMessage,
  };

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
      {isOwner && screen === 'home' && <Home {...actions} />}
      {isManager && screen === 'home' && <ManagerHome {...actions} />}
      {user && !isOwner && !isManager && screen === 'home' && (
        <button type="button" className="primary wide" onClick={actions.onAddSales}>Add sales</button>
      )}
      {user && screen === 'sales' && (
        <AddSales
          sales={editedSales}
          onlyRecent={!isOwner && !isManager}
          onSaved={goHome}
          onCancel={() => goHome()}
        />
      )}
      {(isOwner || isManager) && screen === 'expense' && (
        <AddExpense canAddPay={isOwner} onSaved={goHome} onCancel={() => goHome()} />
      )}
    </main>
  );
}
