# ZestPin roadmap

**Goal:** help independent restaurant owners understand their business without accounting or technical knowledge.

**First pilot:** Akbar Restaurant.

There are no dates. Each phase ends with something that works, and the next phase starts only when the "Done when" line is true.

## Up next, in order

1. Get ready to go online: a time zone for each restaurant, confirming emails, and backups
2. Hosting, with zestpin.com connected to it
3. Faster expenses: a quick-add button, entry in under 10 seconds, and editing
4. Pilot at Akbar Restaurant, and show it to 2 or 3 other owners
5. Receipt scanning
6. Weekly summary
7. Questions answered by AI

In between: employees and pay, the front page's design inside the app, and tests on GitHub after every push. What pilot owners say can change this order.

A phone app comes later, built from the same code. See the [mobile plan](docs/mobile-plan.md).

## Done

- [x] First running backend
- [x] Daily sales and expenses saved in PostgreSQL, each row linked to one restaurant
- [x] Profit by day, week and month, with costs such as rent split across the month
- [x] Website Home screen
- [x] Sign-up, login, roles and invites
- [x] Professional front page
- [x] History of every sale and expense change

## Phase 1: Finish the everyday basics

- [x] Add sales and Add expense screens
- [x] Warning before adding the same expense twice
- [ ] Move the website from JavaScript to TypeScript
- [ ] Run all tests on GitHub after every push (GitHub Actions)
- [x] See and remove sales and expenses
- [x] Edit sales without removing them first
- [ ] Edit expenses without removing them first
- [x] Show where the money went, by category
- [x] Name what was paid inside a category, such as Electricity, or type your own
- [x] Bottom menu on phones
- [ ] Quick-add button, with an expense saved in under 10 seconds
- [ ] Employees with hourly, weekly, monthly or yearly pay, counted automatically (fictional people until Phase 2 is done)
- [x] Look back at any month or year
- [ ] Profit margin
- [ ] Polished design with light and dark mode
- [ ] Architecture document

**Done when:** a day's sales can be entered in under 30 seconds, and any mistake can be fixed on the website.

## Phase 2: ZestPin Secure, part 1

- [x] Accounts with secure password hashing (Spring Security)
- [x] Limit repeated wrong passwords
- [x] Reset a forgotten password with a one-time email link
- [ ] Confirm the email at sign-up, so a typo can't send someone's reset link to a stranger
- [ ] Limit sign-ups and reset requests from one place
- [x] Owner, manager and staff roles
- [x] Every request checked: who is this, and do they belong to this restaurant?
- [x] Add and remove staff access
- [x] Audit log of every sale and expense change, seen only by the owner

**Done when:** tests prove that one restaurant can't see or change another's data, and staff can't open owner-only pages.

## Public website

- [x] Front page with real product pictures, how it works, privacy, plans and common questions
- [x] Logo
- [ ] Restaurant photos, with permission from whoever took them
- [ ] Reviews from real owners, with their permission, once the pilot has run. Never made-up ones
- [ ] Contact page
- [ ] Privacy policy and terms, checked before real restaurants sign up
- [x] New name: ZestPin (first called ServeOS)
- [ ] Trademark check on the name before charging anyone
- [x] Own web address: zestpin.com, registered Dec 29, 2026
- [ ] Connect zestpin.com to the website, once hosting is ready
- [ ] Preview picture when the link is shared

**Done when:** a restaurant owner who has never heard of ZestPin can say what it does after 10 seconds on the page.

## Phase 3: Go online and pilot

- [ ] Hosting with HTTPS, and the demo data removed
- [ ] A time zone for each restaurant, so "today" is always right
- [x] Logins that survive a server restart
- [ ] A separate database user for the app that can't change table rules
- [ ] An email service that delivers real emails
- [ ] Automatic backups, plus a practice restore
- [ ] Error monitoring
- [ ] MFA for owners
- [ ] Installable on phones (progressive web app)
- [ ] Second language, chosen with the pilot restaurant

**Done when:** the pilot restaurant uses it every week for a month without reminders. **Stop here and learn before building more.**

## Phase 4: Save owners time

- [ ] Receipt scanning: take a photo, and ZestPin fills in the store, items and total. It sorts items such as chicken or rice, and a person always checks before saving
- [ ] Weekly summary (ZestPin Pulse): what you made, compared with last week, and which cost grew most
- [ ] Recurring expenses
- [ ] Comparisons with earlier periods, trends and charts
- [ ] CSV export, then PDF
- [ ] Break-even calculator

## Phase 5: Delivery and Guard

- [ ] DoorDash and Uber Eats CSV imports
- [ ] Commission and fee tracking, and payout checks
- [ ] Suppliers and price history
- [ ] Alerts for price increases, missing payouts and unusual changes

## Phase 6: Paid product

Start only when several restaurants want to keep using ZestPin.

- [ ] Decide prices with pilot owners
- [ ] Free trial and subscription plans, shown on the front page
- [ ] Stripe billing, so ZestPin never stores card numbers
- [ ] Session and device management, and suspicious login detection
- [ ] Administrator security dashboard
- [ ] Multiple locations

## Mobile app

Start only if the pilot shows that people need more than the installable website. Details are in the [mobile plan](docs/mobile-plan.md).

- [ ] Secure login for apps
- [ ] iPhone and Android apps from the same React code (Capacitor)
- [ ] Fingerprint or face unlock
- [ ] Push notifications
- [ ] Expenses saved offline and sent later

## Phase 7: ZestPin Insights

- [ ] Plain-language questions, such as "Why was this month slow?"
- [ ] Explained recommendations
- [ ] Sales forecasting, once there is enough history

The backend calculates every figure. AI only explains it and never invents a number. It says what changed, and admits when the numbers can't show why. Owners are told what is sent to the AI company before they use it.

## ZestPin Marketing

A separate paid add-on, started after owners pay for the main product.

- [ ] Menus and flyers made from the restaurant's own dishes, prices and photos
- [ ] Draft posts and offers for slow days, based on real sales
- [ ] The owner approves everything before it is used

## Later, if restaurants ask

- **ZestPin Menu:** recipe costs, dish profitability, price suggestions
- **ZestPin Operations:** inventory, low-stock alerts, scheduling, labor costs, checklists
- Cash flow tracking and official delivery integrations
- English, Punjabi, Hindi, Spanish and Urdu (Urdu reads right to left)

## Project rules

- One application, split into clear modules (a modular monolith).
- Every business record belongs to a restaurant.
- Money uses `BigDecimal` in the backend, never `double`.
- Passwords and credentials never go into Git.
- Inputs are validated, and every feature has automated tests.
- Only fictional data during development and in screenshots.
- Large, clear text and plain words, usable on a phone and with a screen reader.
