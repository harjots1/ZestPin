<img src="docs/brand/logo.svg" alt="ZestPin logo: the letter Z on a torn receipt" width="80">

# ZestPin

**Know your daily profit. Run your restaurant smarter.**

*Formerly called ServeOS.*

A simple way for independent restaurants to see whether they made money.

ZestPin is in early development. It saves daily sales and expenses for each restaurant and calculates profit by day, week, month or year. See the [roadmap](ROADMAP.md) and [mobile plan](docs/mobile-plan.md) for what comes next.

> **Not ready for real data.** There are no backups yet, and emails go only to a test inbox, so run it only on your own computer with made-up numbers.

## Progress

| Date | What was added |
|---|---|
| Dec 22, 2026 | Step 1: first running backend |
| Dec 22, 2026 | Step 2: daily sales and expenses saved in PostgreSQL, with 14 automated tests |
| Dec 22, 2026 | Step 3: real profit by day, week and month, with rent spread across its month. 25 automated tests |
| Dec 22, 2026 | Step 4, part 1: website Home screen showing profit in plain words. 9 website tests |
| Dec 22, 2026 | Step 4, part 2: Add sales and Add expense screens, monthly splitting and a duplicate warning. 19 website tests |
| Dec 22, 2026 | Step 4, part 3: list and remove expenses, and a note when sales are missing. 27 backend and 22 website tests |
| Dec 22, 2026 | Step 4, part 4: look back at any day, week, month or year, and remove a day of sales. 31 backend and 29 website tests |
| Dec 22, 2026 | Step 4, part 5: show where the money went, and name utilities, groceries and other costs. 34 backend and 33 website tests |
| Dec 29, 2026 | Step 5, part 1: accounts, login and logout, and each owner can open only their own restaurant. 43 backend and 38 website tests |
| Dec 29, 2026 | Step 5, part 2: only 5 login tries every 15 minutes for each email. 46 backend and 39 website tests |
| Dec 29, 2026 | Step 5, part 3: owner, manager and staff roles, and only the owner sees profit. 51 backend and 41 website tests |
| Dec 29, 2026 | Step 5, part 4: edit a day of sales, and staff can add yesterday when closing runs late. 53 backend and 42 website tests |
| Dec 29, 2026 | Step 5, part 5: invite managers and staff with one-time links, and remove access right away. 60 backend and 46 website tests |
| Dec 29, 2026 | Step 6, part 1: a professional front page with real product pictures, plans and common questions. 60 backend and 48 website tests |
| Dec 29, 2026 | Step 6, part 2: a logo, used on the website and here |
| Dec 29, 2026 | Step 6, part 3: the project, first called ServeOS, is now ZestPin, with a new logo. Older pictures still show the first name |
| Dec 29, 2026 | Step 7, part 1: a history of who added, changed or removed each sale and expense, a bottom menu for owners on phones, and a [mobile plan](docs/mobile-plan.md). 68 backend and 51 website tests |
| Dec 29, 2026 | Step 7, part 2: reset a forgotten password with a one-time email link. 77 backend and 54 website tests |
| Dec 29, 2026 | Step 7, part 3: logins are saved in the database, so restarting ZestPin doesn't log anyone out. 81 backend and 54 website tests |

**The front page** (the receipt uses made-up numbers)

<img src="docs/screenshots/step-6-front-page.png" alt="ZestPin front page asking: Did your restaurant make money today? Beside it, a receipt ends with You made 601.65 dollars" width="820">

<img src="docs/screenshots/step-6-front-page-phone.png" alt="The same front page on a phone" width="270">

**The history: who did what, and when** (made-up people and numbers)

<img src="docs/screenshots/step-7-history.png" alt="History screen on a phone. A manager changed card sales from 805 to 850 dollars, staff added a day, and the owner removed one. A menu at the bottom has Home, History and People" width="270">

**Resetting a forgotten password**

<p>
  <img src="docs/screenshots/step-7-forgot.png" alt="Forgot your password screen that emails a link" width="270">
  <img src="docs/screenshots/step-7-new-password.png" alt="Choose a new password screen, opened from the email" width="270">
</p>

**The website so far: signing up, the login limit, managing people, joining from an invite, the manager and staff screens, editing sales, where the money went, a month with its expenses, a full year, Add sales, and the warning before adding an expense twice** (made-up numbers)

<p>
  <img src="docs/screenshots/step-5-sign-up.png" alt="Create your account screen with restaurant name, email and password" width="270">
  <img src="docs/screenshots/step-5-login-limit.png" alt="Log in screen saying too many tries, wait 15 minutes, then try again" width="270">
  <img src="docs/screenshots/step-5-people.png" alt="People screen where the owner creates an invite link, removes people and cancels invites" width="270">
  <img src="docs/screenshots/step-5-join.png" alt="Join Sample Restaurant screen where an invited manager chooses a password" width="270">
  <img src="docs/screenshots/step-5-manager.png" alt="Manager screen listing one month of sales and expenses, without profit" width="270">
  <img src="docs/screenshots/step-5-staff.png" alt="Staff screen that can only add sales for today or yesterday" width="270">
  <img src="docs/screenshots/step-5-edit-sales.png" alt="Edit sales screen with the saved date and amounts filled in" width="270">
  <img src="docs/screenshots/step-4-categories.png" alt="November 2026 with profit and a bar for each expense category: staff, groceries, rent, utilities and other" width="270">
  <img src="docs/screenshots/step-4-expense-list.png" alt="Home screen showing this month, a note that sales are missing for 20 days, and a list of expenses with Remove buttons" width="270">
  <img src="docs/screenshots/step-4-year.png" alt="Year view of 2025 with sales, expenses and profit for all 12 months" width="270">
  <img src="docs/screenshots/step-4-add-sales.png" alt="Add sales screen with cash, card and delivery amounts and their total" width="270">
  <img src="docs/screenshots/step-4-duplicate-warning.png" alt="Add expense screen asking whether to add the same 180 dollar expense again" width="270">
</p>

**Step 3: profit for one day, calculated from saved sales and expenses** (made-up numbers)

![JSON response showing sales, expenses and profit for December 22](docs/screenshots/step-3-profit.png)

**Step 2: a saved day of sales, with the total worked out by ZestPin** (made-up numbers)

![JSON response showing cash, card and delivery sales with a total of 1460.50](docs/screenshots/step-2-daily-sales.png)

## Built with

- **Website:** React and Vite, tested with Vitest
- **Backend:** Java 21, Spring Boot and Spring Security, tested with JUnit and Testcontainers
- **Database:** PostgreSQL in Docker, with Flyway for table changes

## How it works

```mermaid
flowchart LR
    Website --> Security --> Controller --> Service --> Repository --> PostgreSQL
```

- Every sale and expense belongs to one restaurant.
- People must log in, and the backend checks on every request that the restaurant is theirs.
- Passwords are saved only as bcrypt hashes. Login uses a session cookie with CSRF protection. Sessions are saved in PostgreSQL, without the password or its hash.
- Each email gets 5 login tries in 15 minutes. A successful login starts the count again.
- Invite links work once, for 3 days. Only a hash of the secret in the link is saved.
- Password reset links work once, for 30 minutes, and only their hash is saved. The answer is the same whether or not an email has an account. A new password logs out every device.
- Removing someone ends their open sessions right away.
- Every sale or expense change is saved with its history entry in one transaction, so neither can exist without the other. The database refuses to edit or delete history.
- Money uses `BigDecimal`, so cents are exact.
- Rent is shared across every day of its month, so one day can be compared with another.
- A day's sales can only be entered once.
- Bad data is checked in Java and again by the database.

### Who can do what

The backend checks these rules on every request. The website only hides what a role can't use.

| | Owner | Manager | Staff |
|---|---|---|---|
| Add sales for today or yesterday | Yes | Yes | Yes |
| Add sales for other days, and see, edit and remove sales | Yes | Yes | No |
| Add, see and remove everyday expenses | Yes | Yes | No |
| See and change staff pay | Yes | No | No |
| See profit | Yes | No | No |
| See the history of changes | Yes | No | No |
| Invite and remove people | Yes | No | No |

## Run it on Windows

You need Java 21 (Eclipse Temurin), Node.js and Docker Desktop.

1. Copy `.env.example` to `.env` and choose a password.
2. Start Docker Desktop.
3. Run `start-backend.cmd` and leave it open.
4. In a second window, run `start-website.cmd`.
5. Open <http://localhost:5173>.

Emails from ZestPin, such as password links, appear in a test inbox at <http://localhost:8025>. Nothing is really sent.

## API

| Method | Address | What it does |
|---|---|---|
| POST | `/api/auth/signup` | Create a restaurant and its first account |
| POST | `/api/auth/login` | Log in |
| POST | `/api/auth/logout` | Log out |
| GET | `/api/auth/me` | Who is signed in |
| POST | `/api/auth/forgot` | Email a link for choosing a new password |
| POST | `/api/auth/reset` | Use that link to change the password |
| POST | `/api/auth/invite` | See which restaurant and role an invite is for |
| POST | `/api/auth/join` | Use an invite to create an account |
| GET | `/api/restaurants/{id}/people` | List people |
| DELETE | `/api/restaurants/{id}/people/{accountId}` | Remove a person |
| GET | `/api/restaurants/{id}/invites` | List unused invites |
| POST | `/api/restaurants/{id}/invites` | Create an invite |
| DELETE | `/api/restaurants/{id}/invites/{inviteId}` | Cancel an invite |
| GET | `/api/restaurants/{id}/daily-sales` | List daily sales |
| POST | `/api/restaurants/{id}/daily-sales` | Add one day's sales |
| PUT | `/api/restaurants/{id}/daily-sales/{salesId}` | Change one day's sales |
| DELETE | `/api/restaurants/{id}/daily-sales/{salesId}` | Delete one day's sales |
| GET | `/api/restaurants/{id}/expenses` | List expenses |
| POST | `/api/restaurants/{id}/expenses` | Add an expense |
| DELETE | `/api/restaurants/{id}/expenses/{expenseId}` | Delete an expense |
| GET | `/api/restaurants/{id}/history?before={entryId}` | The newest 50 changes, or the 50 before that entry |
| GET | `/api/restaurants/{id}/profit?period=MONTH&date=2026-12-22` | Profit for a `DAY`, `WEEK`, `MONTH` or `YEAR` up to that date |
| GET | `/api/restaurants/{id}/profit/months?date=2026-12-22` | Profit for each month of that year |

## Run the tests

With Docker running and `JAVA_HOME` set to Java 21, run this in the `backend` folder:

```powershell
.\mvnw.cmd test
```

The tests use their own temporary database.

For the website, run this in the `frontend` folder:

```powershell
npm test
```
