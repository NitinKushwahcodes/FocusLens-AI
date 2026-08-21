# FocusLens AI (v3.0) — See What You Actually Did Today

> Intelligent browser screen-time and activity tracking powered by Gemini 1.5 Flash Vision AI, 5-signal extraction, deterministic combination scoring, and rolling 24-hour cycles.

**Author:** Nitin Kushwah (BS Data Science & AI, IIT Guwahati, 2023–2027)  
**Course:** DA379  
**Repository:** FocusLens AI Full-Stack Platform

---

## 1. System Architecture

```
                                  +---------------------------------------+
                                  |     Chrome Extension (Manifest V3)    |
                                  |  - background.js (Tab & Alarm Events) |
                                  |  - Privacy Blocklist + Debounce (8s)  |
                                  |  - Popup UI & Bearer Auth in Storage  |
                                  +---------------------------------------+
                                                      |
                                           POST /api/activity/capture
                                                      |
                                                      v
+---------------------------------------------------------------------------------------------------+
|                                  Spring Boot 3.3 Backend (Java 17/21)                             |
|                                                                                                   |
|  [Security & Dual-Auth Filter]                                                                    |
|  - Bearer Token (Extension, 30 Days)  /  httpOnly Cookie (Web Dashboard, 24 Hours)                |
|                                                                                                   |
|  [Perception Layer]                                                                               |
|  - GeminiVisionService (Multi-Key Rotation, Sliding-Window Rate Limiter 15 req/min, Fallbacks)   |
|  - Extracts 5 signals: primary_activity, category, is_focused_work, is_passive_consumption, conf  |
|                                                                                                   |
|  [Arbitration Layer]                                                                              |
|  - SignalCombiner (Deterministic resolution, confidence <40 fallback, passive downgrade)        |
|                                                                                                   |
|  [Scoring Layer]                                                                                  |
|  - ScoreCalculator (35+ Verified Domain Override Rules + Category Base Scores 0-100)              |
|                                                                                                   |
|  [Rolling 24h Day Cycle Service]                                                                  |
|  - Anchors "today" to user.tracking_started_at, computing (elapsed / 24h) cycles                 |
|                                                                                                   |
|  [Summary Rollup Service]                                                                         |
|  - Real-time aggregations + Hourly scheduled sweep for completed cycle archiving                 |
+---------------------------------------------------------------------------------------------------+
             |                                                                     |
             v                                                                     v
  +--------------------+                                                +--------------------+
  |   Aiven MySQL 8    |                                                |   React Frontend   |
  |  - users           |                                                |  - Light Theme     |
  |  - screenshots     |                                                |  - usePolling 30s  |
  |  - activity_logs   |                                                |  - Recharts Donut  |
  |  - daily_summaries |                                                |  - Live Timeline   |
  +--------------------+                                                +--------------------+
```

---

## 2. Tech Stack

| Layer | Technologies |
|---|---|
| **Extension** | Chrome Manifest V3, Vanilla JavaScript, Chrome Alarms & Idle APIs |
| **Backend** | Java 17/21, Spring Boot 3.3.2, Spring Data JPA, Spring Security, JJWT, Maven |
| **Database** | MySQL 8 (Aiven Cloud with SSL), H2 (Local Dev/Testing) |
| **AI Vision** | Google Gemini 1.5 Flash Vision (Multi-Key Rotating Client) |
| **Frontend** | React 18, Vite, Tailwind CSS (Light Theme tokens), Recharts, Lucide Icons |
| **Deployment** | Backend on Render / Frontend on Vercel |

---

## 3. Environment Variables

### Backend Configuration (`backend/.env` or Render environment)

| Variable | Description |
|---|---|
| `DB_HOST` | MySQL hostname (e.g. Aiven MySQL host) |
| `DB_PORT` | MySQL port (e.g. `3306` or Aiven SSL port) |
| `DB_NAME` | Database name (`defaultdb` or `focuslens`) |
| `DB_USER` | Database username (`avnadmin` or `root`) |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | 256-bit secret key for HMAC-SHA256 token signing |
| `GEMINI_KEY_1` | Primary Google Gemini API key |
| `GEMINI_KEY_2` | Secondary Gemini API key for rotation & fallback |
| `GEMINI_KEY_3` | Tertiary Gemini API key for rotation & fallback |
| `PORT` | Server port (default `8080`) |

### Frontend Configuration (`frontend/.env` or Vercel environment)

| Variable | Description |
|---|---|
| `VITE_API_BASE_URL` | Base URL of the backend API (e.g. `http://localhost:8080` or Render URL) |

---

## 4. Setup & Running Locally

### 4.1 Prerequisites
- **Java 17+** and **Maven 3.8+**
- **Node.js 18+** and **npm**
- **Google Chrome** browser

### 4.2 Run Backend
```bash
cd backend
mvn clean install -DskipTests
mvn spring-boot:run
```
The backend starts at `http://localhost:8080`. Health check: `http://localhost:8080/health`.

### 4.3 Run Frontend Dashboard
```bash
cd frontend
npm install
npm run dev
```
The dashboard starts at `http://localhost:5173`.

### 4.4 Load Chrome Extension
1. Open Chrome and navigate to `chrome://extensions/`.
2. Enable **Developer mode** (top right toggle).
3. Click **Load unpacked** and select the `extension/` folder in this repository.
4. Click the FocusLens extension icon in the toolbar, accept the privacy consent, and log in.

---

## 5. Rolling 24-Hour Day Cycle Concept

Traditional calendar daily metrics split user activity at midnight, artificially breaking late-night work sessions.  
FocusLens AI anchors each user's day cycle to their exact `tracking_started_at` timestamp.
- If a user starts tracking at **11:00 PM on Aug 20**, their active cycle runs continuously from **11:00 PM to 11:00 PM on Aug 21**.
- The dashboard displays the open cycle range and updates live every 30 seconds via the `usePolling` hook.

---

## 6. API Reference & Postman Collection

The complete Postman collection is available at [`postman/FocusLens.postman_collection.json`](./postman/FocusLens.postman_collection.json).

### Key Endpoints:
- `POST /api/auth/register` — Register a new account
- `POST /api/auth/login` — Login and receive JWT cookie & Bearer token
- `POST /api/activity/capture` — Ingest screenshot & URL (Bearer auth)
- `GET /api/activity/summary/current` — Current rolling 24h cycle summary
- `GET /api/activity/timeline` — Chronological captures with thumbnails
- `GET /api/activity/logs` — Paginated activity logs
- `GET /api/activity/domains` — Top active domain analytics
- `GET /api/activity/categories` — Category breakdown analytics
- `GET /api/screenshots/{id}` — Raw JPEG screenshot stream
- `DELETE /api/user/account` — Cascade delete user data

---

## 7. Known Limitations & Cloud Notes

1. **Render Free-Tier Cold Starts:** Render spins down free web services after 15 minutes of inactivity. Initial startup can take ~30–50 seconds.
2. **Aiven MySQL SSL:** Aiven requires SSL connections. Ensure `?useSSL=true&requireSSL=true` is present in the JDBC connection string.
3. **Gemini Free-Tier Rate Limits:** Google Gemini free tier allows 15 requests/minute per key. FocusLens AI mitigates this using a domain-override bypass and a 3-key sliding-window rotation queue.
