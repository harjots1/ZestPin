import { useEffect } from 'react';

import categoriesPicture from './assets/categories.png';
import peoplePicture from './assets/people.png';
import todayPicture from './assets/today.png';
import './landing.css';

const SHOWCASE = [
  {
    title: 'Closing time takes three numbers',
    text: 'Type in cash, card and delivery sales. ZestPin adds them up, takes away your costs, and tells you if you made money.',
    points: ['Rent and electricity are split across the month', 'Fix a mistake any time', 'A reminder when a day of sales is missing'],
    picture: todayPicture,
    alt: 'ZestPin showing a day with $1,460.50 in sales, $858.85 in expenses and $601.65 profit',
  },
  {
    title: 'See where the money went',
    text: 'Staff, groceries, rent, utilities. Look at one day or a whole year and see what costs you the most.',
    points: ['Look back at any day, week, month or year', 'Name each cost your own way', 'A warning before the same bill is added twice'],
    picture: categoriesPicture,
    alt: 'ZestPin showing a month of expenses with a bar for each category',
  },
  {
    title: 'Share the work, keep profit private',
    text: 'Send your team a link so they can add sales from their own phones. Only you see profit and staff pay.',
    points: ['Staff add sales for today or yesterday', 'Managers handle sales and expenses', 'Remove someone and they’re logged out right away'],
    picture: peoplePicture,
    alt: 'ZestPin showing the people at a restaurant and their roles',
  },
];

const PLANS = [
  {
    name: 'Early access',
    price: 'Free',
    text: 'Everything ZestPin does today, while we’re still building it.',
    points: ['Daily sales and expenses', 'Profit by day, week, month and year', 'Accounts for managers and staff', 'No card needed'],
    ready: true,
  },
  {
    name: 'Plus',
    price: 'Coming later',
    text: 'For owners who want ZestPin to do more of the work. We haven’t set a price yet.',
    points: ['Receipt photos', 'Delivery app fees and payout checks', 'Alerts when supplier prices go up', 'More than one location'],
  },
];

const QUESTIONS = [
  ['Do I need to know accounting?', 'No. If you can read your card machine’s total at closing, you can use ZestPin.'],
  ['Does it replace my accountant?', 'No. ZestPin gives you a daily estimate so you can make decisions sooner. It isn’t tax accounting.'],
  ['Can my staff see how much I make?', 'No. Staff can only add sales. Managers can see sales and expenses, but not profit or staff pay.'],
  ['What if I forget to add a day?', 'Add it later. You can go back to any day, and ZestPin tells you when sales are missing.'],
  ['Does it work on my phone?', 'Yes. Open it in your phone’s browser. There’s nothing to install.'],
];

function Receipt() {
  return (
    <figure className="receipt" aria-label="Example of one day’s profit, with made-up numbers">
      <p className="receipt-name">Your restaurant</p>
      <p>Tuesday, closing time</p>
      <dl>
        <div><dt>Cash</dt><dd>400.00</dd></div>
        <div><dt>Card</dt><dd>850.00</dd></div>
        <div><dt>Delivery apps</dt><dd>210.50</dd></div>
        <div className="receipt-sum"><dt>Sales</dt><dd>1,460.50</dd></div>
        <div><dt>Groceries</dt><dd>−312.40</dd></div>
        <div><dt>Staff</dt><dd>−420.00</dd></div>
        <div><dt>Rent, today’s share</dt><dd>−106.45</dd></div>
        <div><dt>Electricity, today’s share</dt><dd>−20.00</dd></div>
      </dl>
      <p className="receipt-profit">
        You made <strong>$601.65</strong>
      </p>
      <figcaption>Example with made-up numbers</figcaption>
    </figure>
  );
}

// The front page, for people who aren't logged in.
export default function Landing() {
  // The page appears after a short check, so a link such as /#price has to be followed here.
  useEffect(() => {
    document.getElementById(window.location.hash.slice(1))?.scrollIntoView();
  }, []);

  return (
    <div className="landing">
      <div className="hero">
        <header className="bar-top">
          <a className="logo" href="#">
            <img src="/favicon.svg" alt="" width="32" height="32" />
            ZestPin
          </a>
          <nav aria-label="Main">
            <a className="section-link" href="#how">How it works</a>
            <a className="section-link" href="#price">Price</a>
            <a className="section-link" href="#questions">Questions</a>
            <a href="#login">Log in</a>
          </nav>
        </header>
        <div className="hero-main">
          <div>
            <h1>Did your restaurant make money today?</h1>
            <p>
              Add the day’s sales and what you spent. ZestPin gives you the answer in plain words, without a
              spreadsheet.
            </p>
            <a className="cta" href="#signup">Get started free</a>
            <p className="small">Free during early access. No card needed.</p>
          </div>
          <Receipt />
        </div>
      </div>

      <main>
        <section id="how" className="showcase">
          {SHOWCASE.map(({ title, text, points, picture, alt }) => (
            <article key={title}>
              <div>
                <h2>{title}</h2>
                <p>{text}</p>
                <ul className="checks">
                  {points.map((point) => <li key={point}>{point}</li>)}
                </ul>
              </div>
              <div className="stage">
                <img src={picture} alt={alt} width="390" height="760" loading="lazy" />
              </div>
            </article>
          ))}
        </section>

        <section className="safe">
          <div>
            <h2>Your numbers stay yours</h2>
            <p>Money is private, so ZestPin was built around that from the start.</p>
          </div>
          <ul>
            <li><strong>Separate restaurants</strong> Every request is checked, so no other restaurant can open your numbers.</li>
            <li><strong>Protected passwords</strong> We never store your actual password, and repeated wrong tries are blocked.</li>
            <li><strong>You decide who’s in</strong> Invite links work once and expire after 3 days.</li>
          </ul>
        </section>

        <section id="price" className="price">
          <h2>Start free</h2>
          <div className="plans">
            {PLANS.map(({ name, price, text, points, ready }) => (
              <article key={name} className={ready ? 'plan plan-ready' : 'plan'}>
                <h3>{name}</h3>
                <p className="plan-price">{price}</p>
                <p>{text}</p>
                <ul className="checks">
                  {points.map((point) => <li key={point}>{point}</li>)}
                </ul>
                {ready && <a className="cta" href="#signup">Create your account</a>}
              </article>
            ))}
          </div>
        </section>

        <section id="questions" className="questions">
          <h2>Questions owners ask</h2>
          <div>
            {QUESTIONS.map(([question, reply]) => (
              <details key={question}>
                <summary>{question}</summary>
                <p>{reply}</p>
              </details>
            ))}
          </div>
        </section>
      </main>

      <footer>
        <h2>
          Know your daily profit. <br />
          Run your restaurant smarter.
        </h2>
        <a className="cta" href="#signup">Get started free</a>
        <p className="small">ZestPin gives estimates, not tax accounting.</p>
      </footer>
    </div>
  );
}
