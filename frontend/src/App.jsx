import React, { useEffect } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Dashboard from './pages/Dashboard';
import Login from './pages/Login';
import Signup from './pages/Signup';

// Auth sync helper to seamlessly accept token from Extension handoff
function TokenSyncHandler({ children }) {
  useEffect(() => {
    try {
      const params = new URLSearchParams(window.location.search);
      const token = params.get('token');
      if (token) {
        localStorage.setItem('focuslens_token', token);
        params.delete('token');
        params.delete('t');
        const cleanSearch = params.toString() ? `?${params.toString()}` : '';
        window.history.replaceState({}, document.title, `${window.location.pathname}${cleanSearch}`);
      }
    } catch (e) {
      console.warn('Token sync error:', e);
    }
  }, []);

  return children;
}

export default function App() {
  return (
    <BrowserRouter>
      <TokenSyncHandler>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/signup" element={<Signup />} />
          <Route path="/dashboard" element={<Dashboard />} />
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </TokenSyncHandler>
    </BrowserRouter>
  );
}
