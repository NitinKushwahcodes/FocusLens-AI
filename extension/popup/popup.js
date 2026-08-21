// FocusLens AI Extension Popup Logic

const DEFAULT_API_BASE_URL = 'http://localhost:8080';
const DEFAULT_DASHBOARD_URL = 'http://localhost:5173';

document.addEventListener('DOMContentLoaded', async () => {
  // Elements
  const consentSection = document.getElementById('consentSection');
  const authSection = document.getElementById('authSection');
  const mainSection = document.getElementById('mainSection');

  const giveConsentBtn = document.getElementById('giveConsentBtn');
  const trackingToggle = document.getElementById('trackingToggle');
  const trackingStatusText = document.getElementById('trackingStatusText');
  const statusIndicator = document.getElementById('statusIndicator');

  const activeMinutesVal = document.getElementById('activeMinutesVal');
  const productivityScoreVal = document.getElementById('productivityScoreVal');
  const cycleWindowText = document.getElementById('cycleWindowText');

  const authEmail = document.getElementById('authEmail');
  const authPassword = document.getElementById('authPassword');
  const loginBtn = document.getElementById('loginBtn');
  const authError = document.getElementById('authError');

  const openDashboardBtn = document.getElementById('openDashboardBtn');
  const logoutBtn = document.getElementById('logoutBtn');

  // Load storage
  const storage = await chrome.storage.local.get([
    'token',
    'user',
    'consentGiven',
    'trackingEnabled',
    'apiBaseUrl',
    'dashboardUrl'
  ]);

  const apiBaseUrl = storage.apiBaseUrl || DEFAULT_API_BASE_URL;
  const dashboardUrl = storage.dashboardUrl || DEFAULT_DASHBOARD_URL;

  // View state router
  function renderView() {
    consentSection.classList.add('hidden');
    authSection.classList.add('hidden');
    mainSection.classList.add('hidden');

    if (!storage.consentGiven) {
      consentSection.classList.remove('hidden');
      statusIndicator.textContent = 'Setup';
      statusIndicator.className = 'status-badge status-offline';
      return;
    }

    if (!storage.token) {
      authSection.classList.remove('hidden');
      statusIndicator.textContent = 'Sign In';
      statusIndicator.className = 'status-badge status-offline';
      return;
    }

    // Main logged in view
    mainSection.classList.remove('hidden');
    trackingToggle.checked = Boolean(storage.trackingEnabled);
    updateTrackingStatusUI(storage.trackingEnabled);
    loadSummaryData();
  }

  function updateTrackingStatusUI(enabled) {
    if (enabled) {
      trackingStatusText.textContent = 'Active & Logging';
      trackingStatusText.style.color = '#15803D';
      statusIndicator.textContent = 'Live';
      statusIndicator.className = 'status-badge status-active';
    } else {
      trackingStatusText.textContent = 'Paused';
      trackingStatusText.style.color = '#6B7280';
      statusIndicator.textContent = 'Paused';
      statusIndicator.className = 'status-badge status-offline';
    }
  }

  // 1. Consent Handler
  giveConsentBtn.addEventListener('click', async () => {
    storage.consentGiven = true;
    await chrome.storage.local.set({ consentGiven: true });
    renderView();
  });

  // 2. Auth Handler
  loginBtn.addEventListener('click', async () => {
    const email = authEmail.value.trim();
    const password = authPassword.value.trim();

    if (!email || !password) {
      showAuthError('Please enter email and password');
      return;
    }

    loginBtn.disabled = true;
    loginBtn.textContent = 'Signing in...';
    hideAuthError();

    try {
      const resp = await fetch(`${apiBaseUrl}/api/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password })
      });

      const data = await resp.json();

      if (!resp.ok) {
        throw new Error(data.message || 'Login failed');
      }

      storage.token = data.token;
      storage.user = { id: data.id, username: data.username, email: data.email };
      storage.trackingEnabled = true;

      await chrome.storage.local.set({
        token: data.token,
        user: storage.user,
        trackingEnabled: true
      });

      renderView();
    } catch (err) {
      showAuthError(err.message || 'Unable to connect to server');
    } finally {
      loginBtn.disabled = false;
      loginBtn.textContent = 'Sign In';
    }
  });

  // 3. Tracking Toggle
  trackingToggle.addEventListener('change', async (e) => {
    const enabled = e.target.checked;
    storage.trackingEnabled = enabled;
    await chrome.storage.local.set({ trackingEnabled: enabled });
    updateTrackingStatusUI(enabled);
  });

  // 4. Open Dashboard
  openDashboardBtn.addEventListener('click', () => {
    chrome.tabs.create({ url: dashboardUrl });
  });

  // 5. Logout
  logoutBtn.addEventListener('click', async () => {
    await chrome.storage.local.remove(['token', 'user']);
    storage.token = null;
    storage.user = null;
    storage.trackingEnabled = false;
    await chrome.storage.local.set({ trackingEnabled: false });
    renderView();
  });

  // Fetch live rolling summary
  async function loadSummaryData() {
    if (!storage.token) return;

    try {
      const resp = await fetch(`${apiBaseUrl}/api/activity/summary/current`, {
        headers: {
          'Authorization': `Bearer ${storage.token}`,
          'Accept': 'application/json'
        }
      });

      if (resp.status === 401) {
        // Token expired
        await chrome.storage.local.remove(['token', 'user']);
        storage.token = null;
        renderView();
        return;
      }

      if (resp.ok) {
        const data = await resp.json();
        activeMinutesVal.textContent = `${data.totalActiveMinutes || 0}m`;
        productivityScoreVal.textContent = data.productivityAvg ? `${data.productivityAvg}%` : '--';

        if (data.cycleStartAt && data.cycleEndAt) {
          const start = new Date(data.cycleStartAt);
          const end = new Date(data.cycleEndAt);
          const formatTime = (d) => d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
          cycleWindowText.textContent = `${formatTime(start)} – ${formatTime(end)} (${data.isComplete ? 'Complete' : 'In Progress'})`;
        }
      }
    } catch (e) {
      console.warn('Popup summary fetch error:', e);
    }
  }

  function showAuthError(msg) {
    authError.textContent = msg;
    authError.classList.remove('hidden');
  }

  function hideAuthError() {
    authError.classList.add('hidden');
  }

  // Initial render
  renderView();
});
