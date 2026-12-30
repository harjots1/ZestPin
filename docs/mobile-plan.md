# Mobile plan

ZestPin starts as a website that works well on phones. Later, the same React code can go inside an iPhone and Android app with [Capacitor](https://capacitorjs.com). One backend and one database serve all of them.

Reviewed Dec 29, 2026. Nothing needs to be rebuilt.

## Ready now

- **One API for every screen.** The website already gets everything through `/api`.
- **The backend makes the decisions.** It does the money math and checks roles, so an app can't show a different profit or skip a rule.
- **All requests go through one file,** `frontend/src/api.js`, so the server address and login method can change in one place.
- **Phone-size screens,** large buttons, and a bottom menu for owners.

## What has to change

| Today | Problem for mobile | Change | When |
|---|---|---|---|
| No app icon file (manifest) or service worker | Can't be installed properly | Add both. Cache the screens, never the money data | With hosting, because it needs HTTPS |
| "Today" comes from the server's clock | An online server may be in another time zone, so late sales could be refused or land on the wrong day | Save a time zone for each restaurant | Before hosting |
| Logins are kept in the server's memory | Every restart logs everyone out | Keep sessions in PostgreSQL | Before hosting |
| Screens have no web address | The phone's back button leaves ZestPin | Give each screen an address | With the installable version |
| No file storage | Nowhere to keep receipt photos | Private storage, size and type checks, access checked for each restaurant | Receipt photos |
| Login uses a cookie that belongs to the website | A store app loads from a different address, where phones can block that cookie | Add app login with short-lived tokens, kept in the phone's secure storage and possible to cancel. The website keeps its cookie | Store app |
| The website calls `/api` on its own address | A store app has no server at that address | Make the server address a setting, and allow only our own app's address (CORS) | Store app |
| Sending an expense twice saves it twice | A phone that loses signal will try again | Give each entry a unique ID made on the phone, and save each ID once | Offline entry |
| The last save wins | Two people could overwrite each other | Add a version number and ask the person when both changed it | Offline entry |

## Order

1. **Phone-friendly website:** bottom menu (done), then a quick-add button and expense entry in under 10 seconds.
2. **Installable website:** time zone, saved sessions, screen addresses, app icon. Comes with hosting.
3. **Pilot.** Find out whether people really need a store app.
4. **Receipt photos** with the phone's camera. This works on the website too.
5. **Store apps with Capacitor:** app login, fingerprint or face unlock, push notifications.
6. **Offline expenses** that sync later. This is the hardest part, so it comes last.

## Before the app stores

- Both stores review apps, and Apple can reject one that is only a wrapped website. Camera, notifications and face unlock help here.
- People must be able to delete their account from inside the app.
- Apple and Google have their own payment rules for subscriptions. Read them before choosing prices.
- Both charge for a developer account, and building for iPhone needs a Mac or a cloud build service.

Store rules change, so check them again before starting.
