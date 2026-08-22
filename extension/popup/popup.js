// FocusLens AI Extension Popup Logic

const DEFAULT_API_BASE_URL = 'https://focuslens-ai.onrender.com';
const DEFAULT_DASHBOARD_URL = 'https://focus-lens-ai.vercel.app';

document.addEventListener('DOMContentLoaded', async () => {
  // Sections
  const consentSection = document.getElementById('consentSection');
  const authSection = document.getElementById('authSection');
  const mainSection = document.getElementById('mainSection');

  // Sub-views in Auth
  const loginView = document.getElementById('loginView');
  const signupView = document.getElementById('signupView');
  const showSignupBtn = document.getElementById('showSignupBtn');
  const showLoginBtn = document.getElementById('showLoginBtn');

  // Buttons & Controls
  const giveConsentBtn = document.getElementById('giveConsentBtn');
  const trackingToggle = document.getElementById('trackingToggle');
  const trackingStatusText = document.getElementById('trackingStatusText');
  const statusIndicator = document.getElementById('statusIndicator');

  // Main View Metrics
  const activeMinutesVal = document.getElementById('activeMinutesVal');
  const productivityScoreVal = document.getElementById('productivityScoreVal');
  const cycleWindowText = document.getElementById('cycleWindowText');

  // Login Form Elements
  const loginEmail = document.getElementById('loginEmail');
  const loginPassword = document.getElementById('loginPassword');
  const loginBtn = document.getElementById('loginBtn');

  // Signup Form Elements
  const signupUsername = document.getElementById('signupUsername');
  const signupEmail = document.getElementById('signupEmail');
  const signupPassword = document.getElementById('signupPassword');
  const signupBtn = document.getElementById('signupBtn');

  // Common Error Container
  const authError = document.getElementById('authError');

  // Action Buttons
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

  let apiBaseUrl = storage.apiBaseUrl || DEFAULT_API_BASE_URL;
  if (apiBaseUrl.includes('localhost') || apiBaseUrl.includes('127.0.0.1')) {
    apiBaseUrl = DEFAULT_API_BASE_URL;
  }
  let dashboardUrl = storage.dashboardUrl || DEFAULT_DASHBOARD_URL;
  if (dashboardUrl.includes('localhost') || dashboardUrl.includes('127.0.0.1')) {
    dashboardUrl = DEFAULT_DASHBOARD_URL;
  }

  // View state router
  function renderView() {
    hideAuthError();
    consentSection.classList.add('hidden');
    authSection.classList.add('hidden');
    mainSection.classList.add('hidden');

    if (!storage.consentGiven) {
      consentSection.classList.remove('hidden');
      statusIndicator.textContent = 'Welcome';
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

  // 2. Auth Sub-view Switchers
  showSignupBtn.addEventListener('click', () => {
    hideAuthError();
    loginView.classList.add('hidden');
    signupView.classList.remove('hidden');
    statusIndicator.textContent = 'Sign Up';
  });

  showLoginBtn.addEventListener('click', () => {
    hideAuthError();
    signupView.classList.add('hidden');
    loginView.classList.remove('hidden');
    statusIndicator.textContent = 'Sign In';
  });

  // 3. Login Handler
  loginBtn.addEventListener('click', async () => {
    const email = loginEmail.value.trim();
    const password = loginPassword.value.trim();

    if (!email || !password) {
      showAuthError('Please enter email/username and password');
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
        throw new Error(data.message || 'Invalid credentials');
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

  // 4. Signup Handler (Registers user and automatically signs in)
  signupBtn.addEventListener('click', async () => {
    const username = signupUsername.value.trim();
    const email = signupEmail.value.trim();
    const password = signupPassword.value.trim();

    if (!username || !email || !password) {
      showAuthError('Please fill in all fields');
      return;
    }

    if (password.length < 6) {
      showAuthError('Password must be at least 6 characters');
      return;
    }

    signupBtn.disabled = true;
    signupBtn.textContent = 'Creating account...';
    hideAuthError();

    try {
      const resp = await fetch(`${apiBaseUrl}/api/auth/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, email, password })
      });

      const data = await resp.json();

      if (!resp.ok) {
        throw new Error(data.message || 'Account creation failed');
      }

      // Immediately store token & user info and mark tracking enabled
      storage.token = data.token;
      storage.user = { id: data.id, username: data.username, email: data.email };
      storage.trackingEnabled = true;

      await chrome.storage.local.set({
        token: data.token,
        user: storage.user,
        trackingEnabled: true
      });

      // Direct transition to main tracking view
      renderView();
    } catch (err) {
      showAuthError(err.message || 'Unable to connect to server');
    } finally {
      signupBtn.disabled = false;
      signupBtn.textContent = 'Create Account';
    }
  });

  // 5. Tracking Toggle
  trackingToggle.addEventListener('change', async (e) => {
    const enabled = e.target.checked;
    storage.trackingEnabled = enabled;
    await chrome.storage.local.set({ trackingEnabled: enabled });
    updateTrackingStatusUI(enabled);
  });

  // 6. Open Dashboard (Seamless auth handoff & cache busting)
  openDashboardBtn.addEventListener('click', async () => {
    const baseUrl = storage.dashboardUrl || DEFAULT_DASHBOARD_URL;
    const targetUrl = storage.token 
      ? `${baseUrl}/dashboard?token=${encodeURIComponent(storage.token)}&t=${Date.now()}`
      : `${baseUrl}/dashboard?t=${Date.now()}`;

    try {
      // Find if dashboard tab is already open
      const tabs = await chrome.tabs.query({ url: `${baseUrl}/*` });
      if (tabs && tabs.length > 0) {
        // Hard-navigate the existing tab to bust cache and apply updates
        await chrome.tabs.update(tabs[0].id, { url: targetUrl, active: true });
        if (tabs[0].windowId) {
          chrome.windows.update(tabs[0].windowId, { focused: true });
        }
      } else {
        chrome.tabs.create({ url: targetUrl });
      }
    } catch (e) {
      chrome.tabs.create({ url: targetUrl });
    }
  });

  // 7. Logout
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
        // Token expired or invalid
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
    authError.textContent = '';
    authError.classList.add('hidden');
  }

  // Initial render
  renderView();
});
