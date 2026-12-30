import { useEffect, useState } from 'react';

import AddExpense from './AddExpense.jsx';
import AddSales from './AddSales.jsx';
import { getMe, logOut, onSignedOut } from './api.js';
import History from './History.jsx';
import Forgot from './Forgot.jsx';
import Home from './Home.jsx';
import Join from './Join.jsx';
import Landing from './Landing.jsx';
import ManagerHome from './ManagerHome.jsx';
import NewPassword from './NewPassword.jsx';
import People from './People.jsx';
import Tabs from './Tabs.jsx';
import Welcome from './Welcome.jsx';

const TODAY = { period: 'DAY', date: null };

export default function App() {
  // undefined means "still checking", and null means nobody is signed in.
  const [user, setUser] = useState(undefined);
  // The part of the address after #: #login, #signup, #forgot, #invite=SECRET or #reset=SECRET
  const [address, setAddress] = useState(window.location.hash);
  const secrets = new URLSearchParams(address.slice(1));
  const invite = secrets.get('invite');
  const reset = secrets.get('reset');
  // Links from an email or invite come first, even when someone is already logged in.
  const forgot = address === '#forgot';
  const openedLink = Boolean(invite || reset || forgot);
  const [screen, setScreen] = useState('home');
  const [view, setView] = useState(TODAY);
  const [editedSales, setEditedSales] = useState(null);
  const [message, setMessage] = useState('');

  useEffect(() => {
    onSignedOut(() => {
      setUser(null);
      goTo('#login');
      setMessage('Please log in again.');
    });
    getMe()
      .then(setUser)
      .catch(() => setUser(null));
  }, []);

  // Links that only change the part after # don't reload the page.
  useEffect(() => {
    const check = () => setAddress(window.location.hash);
    window.addEventListener('hashchange', check);
    return () => window.removeEventListener('hashchange', check);
  }, []);

  function goTo(hash) {
    window.history.replaceState(null, '', window.location.pathname + hash);
    setAddress(hash);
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
    goTo('');
    setUser(account);
    setView(TODAY);
    goHome();
  }

  // The backend just ended every session for that account, so ask again who is signed in.
  async function passwordChanged() {
    setUser(await getMe().catch(() => null));
    goTo('#login');
    setMessage('Your password was changed. Log in with the new one.');
  }

  async function leave() {
    try {
      await logOut();
      setUser(null);
      goTo('#login');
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

  // The menu hides while a form is open, so a stray tap can't throw away what someone typed.
  const showTabs = isOwner && !openedLink && ['home', 'history', 'people'].includes(screen);

  const wantsAccount = address === '#login' || address === '#signup';
  if (user === null && !openedLink && !wantsAccount) return <Landing />;

  return (
    <main className={showTabs ? 'page with-tabs' : 'page'}>
      <header className="top">
        <div>
          <h1 className="brand">{user === null && !openedLink ? <a href="#">ZestPin</a> : 'ZestPin'}</h1>
          {user && !openedLink && <p className="hint">{user.restaurantName}</p>}
        </div>
        {user && !openedLink && (
          <button type="button" className="quiet" onClick={leave}>
            Log out
          </button>
        )}
      </header>
      {showTabs && <Tabs screen={screen} onOpen={open} />}
      <p role="status" className="saved">{message}</p>

      {invite && <Join token={invite} onSignedIn={signedIn} onCancel={() => goTo('')} />}
      {!invite && reset && (
        <NewPassword key={reset} token={reset} onChanged={passwordChanged} onNewLink={() => goTo('#forgot')} />
      )}
      {forgot && <Forgot onBack={() => goTo('#login')} />}
      {!openedLink && (
        <>
          {user === undefined && <p>Loading…</p>}
          {user === null && (
            <Welcome
              key={address}
              startAsNew={address === '#signup'}
              onSignedIn={signedIn}
              onForgot={() => {
                setMessage('');
                goTo('#forgot');
              }}
            />
          )}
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
          {isOwner && screen === 'people' && <People onMessage={setMessage} />}
          {isOwner && screen === 'history' && <History myEmail={user.email} />}
        </>
      )}
    </main>
  );
}
