import React, { useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api/axios';
import usePolling from '../hooks/usePolling';
import SummaryCards from '../components/SummaryCards';
import ProductivityScore from '../components/ProductivityScore';
import CategoryChart from '../components/CategoryChart';
import DomainTracker from '../components/DomainTracker';
import ActivityTimeline from '../components/ActivityTimeline';
import ScreenshotViewer from '../components/ScreenshotViewer';
import { LogOut, RefreshCw, Clock, Calendar } from 'lucide-react';

export default function Dashboard() {
  const navigate = useNavigate();
  const [summary, setSummary] = useState(null);
  const [timeline, setTimeline] = useState([]);
  const [loading, setLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [selectedScreenshot, setSelectedScreenshot] = useState(null);
  const [lastUpdated, setLastUpdated] = useState(new Date());
  const isLocalHost = typeof window !== 'undefined' && (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1');
  const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL || (isLocalHost ? 'http://localhost:8080' : 'https://focuslens-ai.onrender.com')).replace(/c\/?$/, '').replace(/\/$/, '');

  // Core data fetcher
  const fetchDashboardData = useCallback(async () => {
    try {
      // Synchronously sync token from URL query if present
      if (typeof window !== 'undefined' && window.location.search) {
        const urlParams = new URLSearchParams(window.location.search);
        const urlToken = urlParams.get('token');
        if (urlToken) {
          localStorage.setItem('focuslens_token', urlToken);
          urlParams.delete('token');
          urlParams.delete('t');
          const cleanSearch = urlParams.toString() ? `?${urlParams.toString()}` : '';
          window.history.replaceState({}, document.title, `${window.location.pathname}${cleanSearch}`);
        }
      }

      const activeToken = localStorage.getItem('focuslens_token');
      if (!activeToken) {
        navigate('/login');
        return;
      }

      setIsRefreshing(true);
      const [summaryRes, logsRes] = await Promise.all([
        api.get('/api/activity/summary/current'),
        api.get('/api/activity/logs?page=0&size=100'),
      ]);

      setSummary(summaryRes.data);
      const logs = logsRes.data?.content || (Array.isArray(logsRes.data) ? logsRes.data : []);
      setTimeline(logs);
      setLastUpdated(new Date());
    } catch (err) {
      console.error('Failed to load dashboard data:', err);
    } finally {
      setLoading(false);
      setIsRefreshing(false);
    }
  }, []);

  // v3 LIVE POLLING FIX: Polls every 30 seconds to keep dashboard synced with extension captures
  usePolling(fetchDashboardData, 30000);

  const handleLogout = async () => {
    try {
      await api.post('/api/auth/logout');
    } catch (ignored) {}
    localStorage.removeItem('focuslens_token');
    localStorage.removeItem('focuslens_user');
    navigate('/login');
  };

  // Format cycle range
  const formatCycleWindow = () => {
    if (!summary?.cycleStartAt || !summary?.cycleEndAt) {
      return 'Initializing rolling 24h cycle...';
    }
    const start = new Date(summary.cycleStartAt);
    const end = new Date(summary.cycleEndAt);
    const options = { hour: '2-digit', minute: '2-digit' };
    const dateStr = start.toLocaleDateString([], { month: 'short', day: 'numeric' });
    const startTimeStr = start.toLocaleTimeString([], options);
    const endTimeStr = end.toLocaleTimeString([], options);
    const status = summary.isComplete ? 'Cycle Completed' : 'In Progress (Live)';

    return `Cycle: ${dateStr}, ${startTimeStr} – ${endTimeStr} • ${status}`;
  };

  return (
    <div className="min-h-screen bg-bg text-text-primary flex flex-col">
      {/* Top Navigation */}
      <header className="bg-surface border-b border-border sticky top-0 z-30 shadow-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          {/* Brand */}
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-accent-start to-accent-end flex items-center justify-center text-white shadow-sm">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5">
                <circle cx="12" cy="12" r="10" />
                <circle cx="12" cy="12" r="4" fill="currentColor" />
              </svg>
            </div>
            <div>
              <h1 className="text-lg font-bold tracking-tight text-text-primary">
                FocusLens AI
              </h1>
              <p className="text-[11px] text-text-secondary hidden sm:block">
                See what you actually did today
              </p>
            </div>
          </div>

          {/* Header Actions */}
          <div className="flex items-center gap-3">
            <button
              onClick={() => navigate('/history')}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-border text-xs font-semibold text-text-secondary hover:text-text-primary hover:bg-surface-alt transition-colors"
              title="View Past Daily Cycle Summaries"
            >
              <Calendar size={14} />
              <span>History</span>
            </button>

            <button
              onClick={fetchDashboardData}
              disabled={isRefreshing}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-border text-xs font-semibold text-text-secondary hover:text-text-primary hover:bg-surface-alt transition-colors"
              title="Manual Refresh"
            >
              <RefreshCw size={13} className={isRefreshing ? 'animate-spin text-indigo-600' : ''} />
              <span className="hidden sm:inline">Refresh</span>
            </button>

            <button
              onClick={handleLogout}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold text-red-600 hover:bg-red-50 transition-colors"
            >
              <LogOut size={14} />
              <span className="hidden sm:inline">Sign Out</span>
            </button>
          </div>
        </div>
      </header>

      {/* Main Container */}
      <main className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6 flex-1 space-y-6">
        {/* Rolling 24h Cycle Banner */}
        <div className="bg-surface rounded-xl p-4 border border-border shadow-card flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-gradient-to-r from-white via-indigo-50/20 to-white">
          <div className="flex items-center gap-2.5">
            <div className="p-2 rounded-lg bg-indigo-50 text-indigo-600">
              <Clock size={18} />
            </div>
            <div>
              <p className="text-xs font-bold uppercase tracking-wider text-indigo-700">
                Rolling 24-Hour Cycle Window
              </p>
              <h2 className="text-sm font-semibold text-text-primary">
                {formatCycleWindow()}
              </h2>
            </div>
          </div>
          <div className="flex items-center gap-2 text-[11px] text-text-secondary">
            <span className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse"></span>
            <span>Live polling every 30s • Last updated: {lastUpdated.toLocaleTimeString()}</span>
          </div>
        </div>

        {loading ? (
          <div className="flex flex-col items-center justify-center py-24 text-text-secondary gap-3">
            <RefreshCw size={28} className="animate-spin text-indigo-600" />
            <p className="text-sm font-medium">Loading your activity insights...</p>
          </div>
        ) : (
          <>
            {/* 4 KPI Cards */}
            <SummaryCards summary={summary} />

            {/* Productivity Gauge */}
            <ProductivityScore
              score={summary?.productivityAvg || 0}
              summaryText={summary?.aiDailySummary}
            />

            {/* Visual Charts Grid (Category Donut & Domain Tracker) */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              <CategoryChart categoryBreakdown={summary?.categoryBreakdown || {}} />
              <DomainTracker domainBreakdown={summary?.domainBreakdown || {}} />
            </div>

            {/* Activity Timeline */}
            <ActivityTimeline
              items={timeline}
              onSelectScreenshot={setSelectedScreenshot}
              apiBaseUrl={apiBaseUrl}
            />
          </>
        )}
      </main>

      {/* Screenshot Detail Modal */}
      {selectedScreenshot && (
        <ScreenshotViewer
          item={selectedScreenshot}
          onClose={() => setSelectedScreenshot(null)}
          apiBaseUrl={apiBaseUrl}
        />
      )}

      {/* Footer */}
      <footer className="border-t border-border bg-surface py-4 text-center text-xs text-text-secondary">
        <a
          href="https://www.linkedin.com/in/nitin-kushwah-iitg/"
          target="_blank"
          rel="noopener noreferrer"
          className="hover:text-text-primary transition-colors"
        >
          Nitin Kushwah
        </a>
      </footer>
    </div>
  );
}
