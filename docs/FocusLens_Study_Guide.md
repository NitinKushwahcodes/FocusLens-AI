# FocusLens AI — Comprehensive Engineering & Architectural Study Guide

**Author:** Nitin Kushwah (BS Data Science & AI, IIT Guwahati, 2023–2027)  
**Course:** DA379  
**System Version:** 3.0.0 (Production Release)  

---

## 1. Executive Summary & Problem Formulation

### 1.1 The Blindspot of URL-Only Tracking
Traditional employee and personal monitoring applications (e.g., Hubstaff, Time Doctor, RescueTime) log raw domain names and window titles. This methodology fails in modern cloud workflows:
- A user on `github.com` could be actively reviewing complex pull requests (high productivity) or passively browsing meme repositories (low productivity).
- A user on `youtube.com` could be studying an Advanced Machine Learning lecture or watching entertainment video shorts.

FocusLens AI resolves this ambiguity by combining **periodic screenshot capture**, **Gemini 1.5 Flash Vision AI structured signal extraction**, and **deterministic combination rules**.

### 1.2 The "AI Signals In, Deterministic Logic Out" Architecture
Rather than asking a Generative AI model to arbitrarily guess a final category and productivity score (which causes variance and hallucination), FocusLens AI splits the pipeline into three isolated layers:
1. **Perception Layer (`GeminiVisionService`)**: Extracts 5 raw structured signals from the screenshot image.
2. **Arbitration Layer (`SignalCombiner`)**: Deterministically resolves the 5 signals into a single category, handling low-confidence fallbacks and passive downgrades.
3. **Scoring Layer (`ScoreCalculator`)**: Computes a deterministic 0–100 productivity score based on verified domain rules and category base weights.

```
+-------------------+       +-----------------------+       +-------------------+
|  Active Browser   | ----> |  GeminiVisionService  | ----> |  5 Raw Signals:   |
| Screenshot Frame  |       |  (Multi-Key Rotation) |       | - primary_act     |
+-------------------+       +-----------------------+       | - category        |
                                                            | - is_focused      |
                                                            | - is_passive      |
                                                            | - confidence      |
                                                            +-------------------+
                                                                      |
                                                                      v
                                                            +-------------------+
                                                            |  SignalCombiner   |
                                                            | (Deterministic)   |
                                                            +-------------------+
                                                                      |
                                                                      v
                                                            +-------------------+
                                                            |  ScoreCalculator  |
                                                            | (Overrides+Bases) |
                                                            +-------------------+
                                                                      |
                                                                      v
                                                            +-------------------+
                                                            | MySQL + Rollup to |
                                                            | Rolling 24h Cycle |
                                                            +-------------------+
```

---

## 2. Deep Dive: 5-Signal Extraction & Signal Combiner

### 2.1 The 5 Structured Signals

| Signal | Type | Semantic Meaning & Utility |
|---|---|---|
| `primary_activity` | String (1 sentence) | Concrete description of on-screen task (e.g. "Editing React component in VSCode"). |
| `category` | Enum | AI model's category estimation (`CODING`, `LEARNING`, `WORK`, `ENTERTAINMENT`, `BROWSING`, `OTHER`). |
| `is_focused_work` | Boolean | True only if user is actively engaged (typing code, writing docs, reviewing diffs). |
| `is_passive_consumption` | Boolean | True if user is consuming infinite-scroll feeds or passive video playback. |
| `confidence` | Integer (0–100) | Self-assessed certainty metric from Gemini Vision AI. |

### 2.2 Signal Combiner Decision Matrix

The `SignalCombiner` implements deterministic rules to ensure system stability:
1. **Rule 1 — Hard Domain Override**: If domain exists in the verified override table (e.g. `github.com`), the rule's category is returned immediately.
2. **Rule 2 — Low Confidence (< 40) Coarse Routing**:
   - If `is_focused_work == true` and not passive $\rightarrow$ `Category.WORK`
   - If `is_passive_consumption == true` $\rightarrow$ `Category.ENTERTAINMENT`
   - If neither $\rightarrow$ `Category.OTHER`
3. **Rule 3 — High Confidence (>= 40) Passive Downgrade**:
   - If raw category is `CODING` or `LEARNING` but `is_passive_consumption == true` $\rightarrow$ downgraded to `Category.BROWSING`.
4. **Rule 4 — High Confidence Passthrough**:
   - Stated category trusted directly.

---

## 3. Deterministic Scoring Engine (`ScoreCalculator`)

### 3.1 Base Scores & Weights

| Category | Base Score (0-100) | Rationale |
|---|---|---|
| `CODING` | 90 | High cognitive load software engineering and technical debugging |
| `LEARNING` | 80 | Active reading of documentation, tutorials, courses |
| `WORK` | 75 | Business productivity (emails, spreadsheets, project boards, meetings) |
| `OTHER` | 50 | Neutral uncategorized tasks |
| `BROWSING` | 35 | Passive consumption, e-commerce, news reading |
| `ENTERTAINMENT` | 15 | Social media, video streaming, gaming |

### 3.2 Domain Override Table (35+ Entries)
- `github.com`, `leetcode.com`, `codeforces.com`, `stackoverflow.com`, `developer.mozilla.org`, `localhost` $\rightarrow$ `CODING`, $+5$ adjustment ($\text{Score} = 95$), `focused = true, passive = false`.
- `coursera.org`, `udemy.com`, `khanacademy.org`, `w3schools.com` $\rightarrow$ `LEARNING`, $+5$ adjustment ($\text{Score} = 85$), `focused = true, passive = false`.
- `docs.google.com`, `sheets.google.com`, `notion.so`, `slack.com`, `teams.microsoft.com` $\rightarrow$ `WORK`, $+0$ adjustment ($\text{Score} = 75$).
- `instagram.com`, `facebook.com`, `reddit.com`, `netflix.com`, `twitter.com` $\rightarrow$ `ENTERTAINMENT`, $+0$ adjustment ($\text{Score} = 15$), `focused = false, passive = true`.
- `youtube.com` $\rightarrow$ No forced override. Ambiguous nature evaluated dynamically per-frame.

---

## 4. Rolling 24-Hour Cycle Mathematical Model (`DailyCycleService`)

### 4.1 The Midnight Boundary Problem
Standard calendar aggregation splits a continuous evening session (e.g. 10:00 PM to 2:00 AM) into two disjoint fragments across calendar midnight.

### 4.2 Mathematical Formalism
Let $T_0$ be the timestamp of the user's first activity capture (`tracking_started_at`).  
Let $T$ be the timestamp of any recorded event ($T \ge T_0$).  
Let $\Delta = 24 \text{ hours} = 86,400,000 \text{ ms}$.

The elapsed time is:
$$\tau = T - T_0$$

The completed cycle index $k \in \mathbb{N}_0$ is given by the floor division:
$$k = \left\lfloor \frac{\tau}{\Delta} \right\rfloor$$

The cycle start timestamp $C_{\text{start}}$ and cycle end timestamp $C_{\text{end}}$ are defined as:
$$C_{\text{start}} = T_0 + k \cdot \Delta$$
$$C_{\text{end}} = C_{\text{start}} + \Delta = T_0 + (k + 1) \cdot \Delta$$

A cycle is complete if and only if:
$$\text{is\_complete} \iff T_{\text{now}} \ge C_{\text{end}}$$

---

## 5. Dual-Mode Authentication Architecture

FocusLens AI implements dual-mode JWT authentication:

| Client Layer | Token Carrier | Expiry Lifetime | Security Attributes |
|---|---|---|---|
| Web Dashboard (React) | `jwt_token` Cookie | 24 Hours (`86,400,000` ms) | `HttpOnly`, `Secure`, `SameSite=None`, `Path=/` |
| Chrome Extension (MV3) | `Authorization: Bearer <token>` | 30 Days (`2,592,000,000` ms) | Persisted in `chrome.storage.local` |

`JwtFilter.java` inspects the inbound request:
1. First evaluates `Authorization` header for `Bearer <token>`.
2. If absent, evaluates `Cookie` headers for `jwt_token`.
3. Validates HMAC-SHA256 signature and populates Spring Security `SecurityContextHolder`.

---

## 6. High-Availability Gemini Multi-Key Rotation & Rate Limiter

- **Quota Tracking:** Free tier permits 15 requests/minute per key.
- **Sliding-Window Implementation:** In-memory `Map<String, Deque<Instant>>` maintains timestamps of requests in the last 60 seconds per key.
- **Cooldown on Error:** Keys returning HTTP 429 or 5xx are marked cooling down for 60 seconds.
- **Graceful Fallback:** If all keys are rate-limited or unavailable, the system never crashes; it synthesizes a fallback signal set (`OTHER`, 0 confidence) and continues saving logs.

---

## 7. Frontend Real-Time Polling Engine (`usePolling`)

To eliminate stale data issues when the dashboard is left open, `usePolling.js` invokes API fetches immediately on mount and on a scheduled 30-second interval:

```javascript
export function usePolling(fetchFn, intervalMs = 30000) {
  const savedCallback = useRef(fetchFn);
  useEffect(() => { savedCallback.current = fetchFn; }, [fetchFn]);
  useEffect(() => {
    if (!intervalMs || intervalMs <= 0) return;
    savedCallback.current();
    const id = setInterval(() => savedCallback.current(), intervalMs);
    return () => clearInterval(id);
  }, [intervalMs]);
}
```
This is cleanly decoupled from the extension's 15–20s capture rate to preserve backend bandwidth on Render's free tier.
