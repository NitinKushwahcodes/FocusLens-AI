# FocusLens AI

FocusLens AI is an intelligent screen-time and activity tracking platform that combines Google Gemini Vision AI, 35+ domain overrides, and a deterministic rule engine to give you an honest picture of your daily productivity. Unlike traditional trackers that rely on simple URL keyword matching or uncalibrated AI score guessing, FocusLens AI captures visual context, extracts structured behavioral signals, and applies transparent scoring logic across rolling 24-hour cycles anchored to your actual work patterns.

---

## 🚀 Get Started

- 📊 **Live Web Dashboard:** [https://focus-lens-ai.vercel.app](https://focus-lens-ai.vercel.app)
- 📦 **Download Chrome Extension:** [FocusLens Chrome Extension v1.0.0 (Zip)](https://github.com/NitinKushwahcodes/FocusLens-AI/releases/download/v1.0.0/focuslens-extension.zip)

### Extension Installation Instructions

1. Download `focuslens-extension.zip` from the link above and extract the contents to a local folder.
2. Open Google Chrome and navigate to `chrome://extensions/`.
3. Enable the **Developer mode** toggle in the top-right corner.
4. Click **Load unpacked** and select the extracted `extension` folder.
5. Click the FocusLens AI icon in your extension toolbar:
   - Accept the privacy notice.
   - Create a new account or log in with existing credentials.
   - Toggle **Active Tracking** to **ON**.

> [!NOTE]
> Chrome will display a standard *"Developer mode extensions"* warning banner on startup or browser reload. This is expected behavior for unpacked Manifest V3 extensions loaded directly outside the Chrome Web Store.

---

## 🖼️ Dashboard Preview

![FocusLens AI Dashboard](docs/dashboard_preview.png)
*(Placeholder: To add a live preview screenshot, place your image at `docs/dashboard_preview.png`)*

---

## ✨ Features

- 👁️ **5-Signal Vision AI Perception:** Google Gemini Vision AI analyzes screen captures to extract primary activity description, category classification, focused work state, passive consumption state, and confidence score.
- ⚡ **Instant Domain Overrides:** 35+ pre-calibrated domains (e.g. GitHub, LeetCode, StackOverflow, YouTube, Docs) instantly bypass AI calls for zero-latency, deterministic categorization.
- 🎯 **Deterministic Scoring Engine:** Combines domain overrides, category base scores (0–100), and passive penalties into consistent, repeatable productivity metrics.
- 🔄 **Rolling 24-Hour Day Cycle:** Day cycles are anchored to your initial install timestamp (`tracking_started_at`), keeping late-night coding sessions intact rather than splitting at calendar midnight.
- 🛡️ **Privacy & Blocklist Protection:** Banking portals, password managers, sensitive internal URLs, and incognito tabs are automatically detected and permanently skipped from capture.
- 📊 **Live-Refreshing Light Dashboard:** Clean modern UI built with Vite, React 18, and Tailwind CSS featuring 30-second live polling, category breakdown donut charts, domain tracking, and top-100 newest-first timeline feed.
- 🧹 **Automated Data Retention Cleanups:** Scheduled background cleanup jobs automatically purge expired raw screenshots after 48 hours and archive daily summaries after 15 days.

---

## 🛠️ Tech Stack

| Component | Technologies |
|---|---|
| **Chrome Extension** | Manifest V3, Vanilla JavaScript, Chrome Alarms & Idle APIs, Storage API |
| **Backend API** | Java 17, Spring Boot 3.3.2, Spring Data JPA, Spring Security, JJWT, Maven |
| **Database** | MySQL 8 (Aiven Cloud with SSL), H2 (Local Dev / Automated Tests) |
| **AI Perception** | Google Gemini Vision AI (`gemini-flash-latest`), Multi-Key Sliding-Window Queue |
| **Frontend App** | React 18, Vite, Tailwind CSS (Light Mode), Recharts, Lucide Icons |
| **Cloud Hosting** | Render (Backend Container), Vercel (Frontend SPA) |

---

## 🏗️ Architecture & AI Signal Pipeline

```
[ Screen Capture / Active Tab ]
               │
               ▼
   ┌───────────────────────┐
   │  Privacy & Blocklist  │ (Skip Banking, Password Managers, Incognito)
   └───────────┬───────────┘
               │
               ▼
   ┌───────────────────────┐
   │   Domain Overrides    │ (Hit 35+ known rules? Bypass Gemini AI)
   └───────────┬───────────┘
               │ (Fallback if unknown)
               ▼
   ┌───────────────────────┐
   │ Gemini Vision Service │ (Extracts 5 structured JSON signals)
   └───────────┬───────────┘
               │
               ▼
   ┌───────────────────────┐
   │    Signal Combiner    │ (Low confidence fallback & passive downgrade)
   └───────────┬───────────┘
               │
               ▼
   ┌───────────────────────┐
   │   Score Calculator    │ (Deterministic 0-100 productivity score)
   └───────────┬───────────┘
               │
               ▼
 [ Aiven MySQL 8 ] ──► [ React Dashboard (30s Polling) ]
```

---

## 💻 Run From Source

### 1. Prerequisites
- **Java 17+** and **Maven 3.8+**
- **Node.js 18+** and **npm**
- **Google Chrome** browser

### 2. Run Backend
```bash
cd backend
mvn clean package -DskipTests
mvn spring-boot:run
```
Backend will start at `http://localhost:8080`.

### 3. Run Frontend
```bash
cd frontend
npm install
npm run dev
```
Frontend dashboard will start at `http://localhost:5173`.

### 4. Load Extension
1. Open `chrome://extensions/` in Chrome.
2. Enable **Developer mode**.
3. Click **Load unpacked** and select the `extension` folder.

---

## ⚠️ Known Limitations & Cloud Behavior

1. **Render Free-Tier Cold Starts:** Render free services spin down after 15 minutes of inactivity. The very first request after sleeping may take 30–50 seconds while the container boots up.
2. **Aiven MySQL Connections:** Aiven Cloud requires SSL. The connection string enforces `sslmode=require`.
3. **Gemini API Rate Limits:** Google Gemini free tier enforces 15 requests/minute per key. FocusLens AI uses domain override short-circuiting and a multi-key sliding-window queue to stay well within limits.

---

## 👤 Credits

Created by [Nitin Kushwah](https://www.linkedin.com/in/nitin-kushwah-iitg/).
