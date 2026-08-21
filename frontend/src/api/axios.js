import axios from 'axios';

// Use environment variable if specified (production), otherwise use relative path with Vite proxy
const baseURL = import.meta.env.VITE_API_BASE_URL || '';

const api = axios.create({
  baseURL: baseURL,
  withCredentials: true,
  withXSRFToken: false, // Prevents Axios internal isURLSameOrigin URL constructor crashes
  headers: {
    'Content-Type': 'application/json',
  },
});

// Attach bearer token if stored (fallback for dual-auth)
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('focuslens_token');
  if (token && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
}, (error) => {
  return Promise.reject(error);
});

// Response error handler
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      // If unauthorized on protected routes, redirect to login
      if (!window.location.pathname.includes('/login') && !window.location.pathname.includes('/signup')) {
        localStorage.removeItem('focuslens_token');
        localStorage.removeItem('focuslens_user');
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export default api;
