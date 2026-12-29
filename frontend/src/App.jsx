import { useEffect, useState } from 'react';

import AddExpense from './AddExpense.jsx';
import AddSales from './AddSales.jsx';
import { getMe, logOut, onSignedOut } from './api.js';
import Home from './Home.jsx';
import Join from './Join.jsx';
import ManagerHome from './ManagerHome.jsx';
import People from './People.jsx';
import Welcome from './Welcome.jsx';

const TODAY = { period: 'DAY', date: null };

// An invite link ends with #invite=SECRET
function inviteInAddress() {
  return new URLSearchParams(window.location.hash.slice(1)).get('invite');
}

export default function App() {
  // undefined means "still checking", and null means nobody is signed in.
  const [user, setUser] = useState(undefined);
  const [invite, setInvite] = useState(inviteInAddress);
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

  // Opening an invite link in a tab that already shows ServeOS doesn't reload the page.
  useEffect(() => {
    const check = () => setInvite(inviteInAddress());
    window.addEventListener('hashchange', check);
    return () => window.removeEventListener('hashchange', check);
  }, []);

  function closeInvite() {
    window.history.replaceState(null, '', window.location.pathname);
    setInvite(null);
  }

  function open(name) {
    setMessage('');
    setScreen(name);
  }

  function goHome(text = '') {
    setMessage(text);
    setScreen('home');
  }

  function signedIn(account) {
    closeInvite();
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
          {user && !invite && <p className="hint">{user.restaurantName}</p>}
        </div>
        {user && !invite && (
          <div className="tools">
            {isOwner && screen !== 'people' && (
              <button type="button" className="quiet" onClick={() => open('people')}>
                People
              </button>
            )}
            <button type="button" className="quiet" onClick={leave}>
              Log out
            </button>
          </div>
        )}
      </header>
      <p role="status" className="saved">{message}</p>

      {invite && <Join token={invite} onSignedIn={signedIn} onCancel={closeInvite} />}
      {!invite && (
        <>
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
          {isOwner && screen === 'people' && <People onBack={() => goHome()} onMessage={setMessage} />}
        </>
      )}
    </main>
  );
}
