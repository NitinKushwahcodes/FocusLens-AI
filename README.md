<h1 align="center">FocusLens AI</h1>



<p align="center">
  <b>See what you actually did today.</b><br/>
  An honest, AI-assisted picture of your daily screen time — built on vision AI, deterministic rules, and a rolling 24-hour day cycle.
</p>

<p align="center">
  <a href="#-get-started">Get Started</a> ·
  <a href="#-features">Features</a> ·
  <a href="#-architecture--ai-signal-pipeline">Architecture</a> ·
  <a href="#-tech-stack">Tech Stack</a> ·
  <a href="#-run-from-source">Run From Source</a> ·
  <a href="#-api-overview">API</a>
</p>

---

## Why FocusLens AI

Most screen-time tools — Hubstaff, Time Doctor, RescueTime — only log which website or app was open. They cannot tell you whether ten minutes on `github.com` was spent writing code or idly browsing repositories, because they never look at what's actually on the screen. They also reset your "day" at midnight, which doesn't match how people actually work — a session that runs from 11 PM to 1 AM gets awkwardly split across two separate reports.

FocusLens AI takes a different approach:

- It reads the **actual content** of the screen using Gemini Vision AI, not just the URL.
- It **never asks the AI for a productivity score directly** — early testing showed this gives inconsistent results for the same screenshot. Instead, the AI only describes what it sees; a separate, fixed set of rules in the backend calculates the score. This keeps results consistent and explainable, not a black box.
- It uses **domain overrides** for 35+ well-known sites (GitHub, LeetCode, Notion, Instagram, etc.) so common cases are instant and never depend on an AI call at all.
- Your "day" runs on a **rolling 24-hour cycle** anchored to when you first installed the extension — not calendar midnight.

---

## 🚀 Get Started

| | |
|---|---|
| 📊 **Live Web Dashboard** | [focus-lens-ai.vercel.app](https://focus-lens-ai.vercel.app) |
| 📦 **Download Extension** | [focuslens-extension.zip (v1.0.0)](https://github.com/NitinKushwahcodes/FocusLens-AI/releases/download/v1.0.0/focuslens-extension.zip) |
| 💻 **Source Code** | You're looking at it |

### Installing the Extension

1. Download `focuslens-extension.zip` from the link above and extract it to a folder on your computer.
2. Open Chrome and go to `chrome://extensions/`.
3. Turn on **Developer mode** (top-right toggle).
4. Click **Load unpacked** and select the extracted `extension` folder.
5. Click the FocusLens AI icon in the toolbar:
   - Read the privacy notice and accept it.
   - Create an account (or log in if you already have one).
   - Turn on tracking.

> **Note:** Chrome shows a "Developer mode extensions" warning banner for any extension loaded this way, outside the Chrome Web Store. This is expected and not a sign of a problem — it's just how Chrome flags unpacked extensions.

---

## ✨ Features

| Feature | What it does |
|---|---|
| **5-signal vision AI reading** | For screenshots not covered by a domain override, Gemini Vision AI returns five structured signals: a one-sentence description, a category guess, whether the activity looks like focused work, whether it looks like passive consumption (watching/scrolling), and a confidence score — rather than a single unexplained guess. |
| **35+ domain overrides** | Well-known sites (GitHub, LeetCode, Stack Overflow, Notion, Slack, Instagram, Netflix, and more) skip the AI call entirely and get an instant, always-consistent category and score. |
| **Deterministic scoring** | Every category has a fixed base score (0–100). The AI signals and domain overrides feed into this fixed logic — the AI never invents the number itself. |
| **Signal combiner** | When Gemini's confidence is low, the system doesn't trust a shaky category guess — it falls back to a simpler, more reliable rule based on the focused-work/passive-consumption signals instead. |
| **Rolling 24-hour day cycle** | Your daily report is anchored to the exact time you first started tracking, not midnight — a late-night session isn't awkwardly split across two days. |
| **Privacy-first capture** | Banking sites, password managers, and incognito tabs are automatically skipped — no screenshot is ever taken. |
| **Live dashboard** | Light-themed React dashboard with 30-second live polling, category/domain charts, and a capped, newest-first activity timeline that stays fast even after hundreds of captures. |
| **Automatic data cleanup** | Screenshots older than 48 hours and daily summaries older than 15 days are cleaned up automatically on a schedule, so storage never grows without bound. |

---

## 🏗️ Architecture & AI Signal Pipeline

```
                     ┌─────────────────────────┐
                     │   Chrome Extension       │
                     │   (screenshot capture)   │
                     └────────────┬─────────────┘
                                  │
                                  ▼
                     ┌─────────────────────────┐
                     │  Privacy & Blocklist     │  Banking / password managers /
                     │  Filter                  │  incognito → skipped entirely
                     └────────────┬─────────────┘
                                  │
                                  ▼
                     ┌─────────────────────────┐
                     │  Domain Override Table   │  35+ known domains →
                     │  (35+ entries)            │  instant category, no AI call
                     └────────────┬─────────────┘
                                  │ unknown domain
                                  ▼
                     ┌─────────────────────────┐
                     │  Gemini Vision Service   │  Returns 5 structured signals:
                     │                          │  description, category,
                     │                          │  focused_work, passive_consumption,
                     │                          │  confidence
                     └────────────┬─────────────┘
                                  │
                                  ▼
                     ┌─────────────────────────┐
                     │  Signal Combiner         │  Low confidence → fallback rule
                     │                          │  High confidence → trust category
                     │                          │  (with a passive-activity check)
                     └────────────┬─────────────┘
                                  │
                                  ▼
                     ┌─────────────────────────┐
                     │  Score Calculator        │  Category base score +
                     │                          │  domain override adjustment →
                     │                          │  final 0–100 score
                     └────────────┬─────────────┘
                                  │
                                  ▼
                     ┌─────────────────────────┐        ┌──────────────────────┐
                     │   Aiven MySQL 8          │───────▶│  React Dashboard      │
                     │   (activity_logs,        │  30s   │  (charts, timeline,   │
                     │   daily_summaries)        │ poll   │   daily summary)      │
                     └─────────────────────────┘        └──────────────────────┘
```

The full reasoning behind each design decision — including why the AI never generates a score directly — is written up in [`docs/FocusLens_Study_Guide.pdf`](docs/FocusLens_Study_Guide.pdf).

---

## 🛠️ Tech Stack

| Component | Technologies |
|---|---|
| **Chrome Extension** | Manifest V3, vanilla JavaScript, Chrome Alarms & Idle APIs, `chrome.storage.local` |
| **Backend API** | Java 17, Spring Boot 3.3.2, Spring Data JPA, Spring Security, JJWT, Maven |
| **Database** | MySQL 8 (Aiven Cloud, SSL) — H2 for local dev/tests |
| **AI** | Google Gemini Vision AI (`gemini-flash-latest`), multi-key sliding-window rotation |
| **Frontend** | React 18, Vite, Tailwind CSS (light theme), Recharts, Lucide Icons |
| **Hosting** | Render (backend), Vercel (frontend) — both free tier |

---

## 📁 Project Structure

```
focuslens-ai/
├── backend/          Spring Boot API — signals, scoring, auth, cleanup jobs
│   └── src/main/java/com/focuslens/
│       ├── controller/    REST endpoints
│       ├── service/       GeminiVisionService, SignalCombiner, ScoreCalculator,
│       │                  DailyCycleService, cleanup jobs
│       ├── entity/        JPA entities
│       ├── repository/    Spring Data repositories
│       └── security/      JWT auth (cookie + Bearer dual mode)
├── extension/        Chrome Manifest V3 extension
│   ├── background.js      Capture logic (event + idle-aware)
│   └── popup/              Auth, consent, tracking toggle
├── frontend/         React dashboard
│   └── src/
│       ├── components/    Charts, timeline, summary cards
│       └── pages/          Dashboard, Login, Signup
├── docs/             Study guide PDF, screenshots
└── postman/          API collection
```

---

## 🔌 API Overview

| Endpoint | Purpose |
|---|---|
| `POST /api/auth/register` / `login` | Account creation and login (returns a token + sets a cookie) |
| `POST /api/activity/capture` | Submit a screenshot for analysis and scoring |
| `GET /api/activity/summary/current` | Current (in-progress) rolling-day summary |
| `GET /api/activity/summary/history` | Past completed daily cycles |
| `GET /api/activity/logs` | Paginated activity timeline (newest first) |
| `GET /api/activity/domains` / `categories` | Aggregated breakdowns for charts |
| `GET /api/screenshots/{id}` | Fetch a stored screenshot image |

Full request/response shapes are in the [Postman collection](postman/FocusLens.postman_collection.json).

---

## 💻 Run From Source

**Prerequisites:** Java 17+, Maven 3.8+, Node.js 18+, npm, Chrome.

```bash
# Backend
cd backend
mvn clean package -DskipTests
mvn spring-boot:run          # starts on http://localhost:8080

# Frontend
cd frontend
npm install
npm run dev                  # starts on http://localhost:5173
```

Then load the `extension/` folder unpacked in `chrome://extensions/` (see install steps above), pointed at `http://localhost:8080` for local development.

---

## ⚠️ Known Limitations

- **Render cold starts:** the free-tier backend spins down after 15 minutes idle — the first request after that takes 30–50 seconds.
- **Aiven SSL:** the database connection requires `sslmode=require`.
- **Gemini rate limits:** the free tier allows 15 requests/minute per key. Domain overrides and multi-key rotation keep normal usage well within this.

---

## 📄 Additional Documentation

- [`docs/FocusLens_Study_Guide.pdf`](docs/FocusLens_Study_Guide.pdf) — full write-up of the architecture and every design decision, in plain language.
- [DA379 Project Report](FocusLens_AI_Report_DA379.pdf) — IEEE-format term project report.

---

## 👤 Credits

Built by [Nitin Kushwah](https://www.linkedin.com/in/nitin-kushwah-iitg/) — B.Sc. (Honours) Data Science and AI, IIT Guwahati.
