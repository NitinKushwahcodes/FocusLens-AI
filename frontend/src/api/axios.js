// FocusLens API Client - Native Fetch with Dual-Auth & Auto Bearer Token

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

async function request(method, path, body = null, customHeaders = {}) {
  const token = localStorage.getItem('focuslens_token');

  // Build clean absolute target URL
  const cleanPath = path.startsWith('/') ? path : `/${path}`;
  const fullUrl = path.startsWith('http://') || path.startsWith('https://')
    ? path
    : `${API_BASE_URL.replace(/\/$/, '')}${cleanPath}`;

  const headers = {
    'Content-Type': 'application/json',
    'Accept': 'application/json',
    ...customHeaders,
  };

  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const options = {
    method: method.toUpperCase(),
    headers,
    credentials: 'include',
  };

  if (body && (method === 'POST' || method === 'PUT' || method === 'PATCH')) {
    options.body = typeof body === 'string' ? body : JSON.stringify(body);
  }

  const response = await fetch(fullUrl, options);

  if (response.status === 401) {
    if (!window.location.pathname.includes('/login') && !window.location.pathname.includes('/signup')) {
      localStorage.removeItem('focuslens_token');
      localStorage.removeItem('focuslens_user');
      window.location.href = '/login';
    }
    const err = new Error('Unauthorized');
    err.response = { status: 401, data: { message: 'Unauthorized' } };
    throw err;
  }

  let data = null;
  const contentType = response.headers.get('content-type');
  if (contentType && contentType.includes('application/json')) {
    data = await response.json();
  } else {
    data = await response.text();
  }

  if (!response.ok) {
    const error = new Error(data?.message || `Request failed with status ${response.status}`);
    error.response = { status: response.status, data };
    throw error;
  }

  return { data, status: response.status, headers: response.headers };
}

const api = {
  get: (url, config = {}) => request('GET', url, null, config.headers),
  post: (url, data, config = {}) => request('POST', url, data, config.headers),
  put: (url, data, config = {}) => request('PUT', url, data, config.headers),
  delete: (url, config = {}) => request('DELETE', url, null, config.headers),
};

export default api;
