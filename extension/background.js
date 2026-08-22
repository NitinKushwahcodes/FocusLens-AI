// FocusLens AI Extension Background Service Worker (Manifest V3)

const DEFAULT_API_BASE_URL = 'https://focuslens-ai.onrender.com';
const DEBOUNCE_INTERVAL_MS = 8000;
const ALARM_INTERVAL_MINUTES = 0.33; // ~20 seconds

const SENSITIVE_PATTERNS = [
  'bank',
  'netbanking',
  'hdfcbank',
  'icicibank',
  'sbi.co.in',
  'axisbank',
  'chase.com',
  'wellsfargo',
  'bankofamerica',
  'citibank',
  'bitwarden.com',
  '1password.com',
  'lastpass.com',
  'dashlane.com',
  'chrome://',
  'chrome-extension://',
  'devtools://',
  'edge://',
  'about:blank',
  'about:config'
];

let lastCaptureTimeByUrl = new Map();
let isCapturing = false;

console.log('[FocusLens SW] Background service worker active. Target API:', DEFAULT_API_BASE_URL);

// Ensure periodic capture alarm exists on SW startup
chrome.alarms.get('focuslens_periodic_capture', (alarm) => {
  if (!alarm) {
    chrome.alarms.create('focuslens_periodic_capture', {
      periodInMinutes: ALARM_INTERVAL_MINUTES
    });
  }
});

// Initialize on install / startup
chrome.runtime.onInstalled.addListener(() => {
  chrome.storage.local.get(['trackingEnabled', 'apiBaseUrl', 'consentGiven'], (res) => {
    if (res.trackingEnabled === undefined) {
      chrome.storage.local.set({ trackingEnabled: false });
    }
    if (!res.apiBaseUrl) {
      chrome.storage.local.set({ apiBaseUrl: DEFAULT_API_BASE_URL });
    }
    if (res.consentGiven === undefined) {
      chrome.storage.local.set({ consentGiven: false });
    }
  });

  chrome.alarms.create('focuslens_periodic_capture', {
    periodInMinutes: ALARM_INTERVAL_MINUTES
  });
});

// Periodic alarm handler (Backup trigger)
chrome.alarms.onAlarm.addListener((alarm) => {
  if (alarm.name === 'focuslens_periodic_capture') {
    // Check if user is active (not idle or screen locked)
    chrome.idle.queryState(15, (idleState) => {
      if (idleState === 'active') {
        captureActiveTab('ALARM_TRIGGER');
      }
    });
  }
});

// Event-driven trigger: Tab updated and completed loading
chrome.tabs.onUpdated.addListener((tabId, changeInfo, tab) => {
  if (changeInfo.status === 'complete' && tab.active) {
    captureActiveTab('TAB_UPDATED');
  }
});

// Event-driven trigger: Tab activated (switched focus)
chrome.tabs.onActivated.addListener((activeInfo) => {
  captureActiveTab('TAB_ACTIVATED');
});

// Core capture and send function
async function captureActiveTab(reason) {
  if (isCapturing) return;

  const storage = await chrome.storage.local.get(['token', 'trackingEnabled', 'consentGiven', 'apiBaseUrl']);
  if (!storage.consentGiven || !storage.trackingEnabled || !storage.token) {
    return;
  }

  try {
    const [activeTab] = await chrome.tabs.query({ active: true, currentWindow: true });
    if (!activeTab || !activeTab.url || activeTab.incognito) {
      return; // Skip incognito or inactive tabs
    }

    const url = activeTab.url;
    const title = activeTab.title || '';

    // Check sensitive site blocklist
    if (isSensitiveUrl(url)) {
      return;
    }

    // 8-second debounce per URL
    const now = Date.now();
    const lastTime = lastCaptureTimeByUrl.get(url) || 0;
    if (now - lastTime < DEBOUNCE_INTERVAL_MS) {
      return;
    }
    lastCaptureTimeByUrl.set(url, now);

    isCapturing = true;

    // Capture visible viewport as JPEG
    chrome.tabs.captureVisibleTab(activeTab.windowId, { format: 'jpeg', quality: 70 }, async (dataUrl) => {
      isCapturing = false;

      if (chrome.runtime.lastError || !dataUrl) {
        return;
      }

      let targetApiUrl = storage.apiBaseUrl || DEFAULT_API_BASE_URL;
      if (targetApiUrl.includes('localhost') || targetApiUrl.includes('127.0.0.1')) {
        targetApiUrl = DEFAULT_API_BASE_URL;
      }

      await sendCapturePayload(targetApiUrl, storage.token, {
        screenshotBase64: dataUrl,
        url: url,
        title: title,
        timestamp: new Date().toISOString()
      });
    });
  } catch (err) {
    isCapturing = false;
    console.error('FocusLens capture error:', err);
  }
}

function isSensitiveUrl(url) {
  if (!url) return true;
  const lower = url.toLowerCase();
  return SENSITIVE_PATTERNS.some(pattern => lower.includes(pattern));
}

async function sendCapturePayload(apiBaseUrl, token, payload) {
  try {
    const response = await fetch(`${apiBaseUrl}/api/activity/capture`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify(payload)
    });

    if (response.status === 401) {
      console.warn('FocusLens session expired. Please re-authenticate.');
    }
  } catch (error) {
    console.warn('FocusLens backend connection failed:', error.message);
  }
}
