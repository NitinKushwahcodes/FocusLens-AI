import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api/axios';
import SummaryCards from '../components/SummaryCards';
import ProductivityScore from '../components/ProductivityScore';
import CategoryChart from '../components/CategoryChart';
import DomainTracker from '../components/DomainTracker';
import { LogOut, Calendar, LayoutDashboard, Clock, RefreshCw } from 'lucide-react';

export default function History() {
  const navigate = useNavigate();
  const [historyList, setHistoryList] = useState([]);
  const [loading, setLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);

  const fetchHistory = async () => {
    try {
      setIsRefreshing(true);
      const res = await api.get('/api/activity/summary/history?limit=7');
      const data = Array.isArray(res.data) ? res.data : [];
      setHistoryList(data);
    } catch (err) {
      console.error('Failed to load summary history:', err);
    } finally {
      setLoading(false);
      setIsRefreshing(false);
    }
  };

  useEffect(() => {
    fetchHistory();
  }, []);

  const handleLogout = async () => {
    try {
      await api.post('/api/auth/logout');
    } catch (ignored) {}
    localStorage.removeItem('focuslens_token');
    localStorage.removeItem('focuslens_user');
    navigate('/login');
  };

  // Format cycle range text
  const formatCycleRange = (startIso, endIso) => {
    if (!startIso || !endIso) return 'Unknown Cycle Period';
    const start = new Date(startIso);
    const end = new Date(endIso);
    const options = { hour: '2-digit', minute: '2-digit' };
    const dateStrStart = start.toLocaleDateString([], { month: 'short', day: 'numeric' });
    const dateStrEnd = end.toLocaleDateString([], { month: 'short', day: 'numeric' });
    const startTime = start.toLocaleTimeString([], options);
    const endTime = end.toLocaleTimeString([], options);

    const sameDay = dateStrStart === dateStrEnd;
    return sameDay
      ? `${dateStrStart}, ${startTime} – ${endTime}`
      : `${dateStrStart}, ${startTime} – ${dateStrEnd}, ${endTime}`;
  };

  // Filter completed cycles (or cycles with logged activity)
  const completedCycles = historyList.filter(
    (item) => item.isComplete || (item.totalActiveMinutes && item.totalActiveMinutes > 0)
  );

  return (
    <div className="min-h-screen bg-bg text-text-primary flex flex-col">
      {/* Header */}
      <header className="bg-surface border-b border-border sticky top-0 z-30 shadow-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          {/* Brand & Nav Link */}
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
                Past Daily Cycle Summaries
              </p>
            </div>
          </div>

          {/* Header Actions */}
          <div className="flex items-center gap-3">
            <button
              onClick={() => navigate('/dashboard')}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-border text-xs font-semibold text-indigo-600 bg-indigo-50/50 hover:bg-indigo-50 transition-colors"
              title="Return to Today's Dashboard"
            >
              <LayoutDashboard size={14} />
              <span>Today's Dashboard</span>
            </button>

            <button
              onClick={fetchHistory}
              disabled={isRefreshing}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-border text-xs font-semibold text-text-secondary hover:text-text-primary hover:bg-surface-alt transition-colors"
              title="Refresh History"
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

      {/* Main Content */}
      <main className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6 flex-1 space-y-8">
        {/* Page Banner */}
        <div className="bg-surface rounded-xl p-5 border border-border shadow-card flex items-center justify-between gap-4 bg-gradient-to-r from-white via-indigo-50/30 to-white">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-xl bg-indigo-50 text-indigo-600">
              <Calendar size={22} />
            </div>
            <div>
              <h2 className="text-base font-bold text-text-primary">
                Daily Cycle History
              </h2>
              <p className="text-xs text-text-secondary mt-0.5">
                Review past 24-hour rolling cycle performance and AI summaries
              </p>
            </div>
          </div>
          <span className="text-xs font-semibold px-3 py-1 rounded-full bg-surface-alt border border-border text-text-secondary">
            Showing up to 7 past cycles
          </span>
        </div>

        {/* Body Content */}
        {loading ? (
          <div className="flex flex-col items-center justify-center py-24 text-text-secondary gap-3">
            <RefreshCw size={28} className="animate-spin text-indigo-600" />
            <p className="text-sm font-medium">Loading cycle history...</p>
          </div>
        ) : completedCycles.length === 0 ? (
          <div className="bg-surface rounded-2xl p-12 border border-border shadow-card text-center max-w-lg mx-auto my-12 space-y-4">
            <div className="w-14 h-14 rounded-2xl bg-indigo-50 text-indigo-600 flex items-center justify-center mx-auto">
              <Clock size={28} />
            </div>
            <div>
              <h3 className="text-base font-bold text-text-primary mb-1">
                Your first full day isn't finished yet
              </h3>
              <p className="text-xs text-text-secondary leading-relaxed">
                Check back after your 24-hour rolling cycle completes. Your archived productivity scores, category breakdowns, and AI summaries will appear here automatically.
              </p>
            </div>
            <button
              onClick={() => navigate('/dashboard')}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold shadow-md transition-colors"
            >
              <LayoutDashboard size={14} />
              <span>Go to Today's Dashboard</span>
            </button>
          </div>
        ) : (
          <div className="space-y-8">
            {completedCycles.map((cycle, index) => (
              <div
                key={cycle.id || index}
                className="bg-surface rounded-2xl border border-border shadow-card overflow-hidden transition-all hover:border-gray-300 space-y-6 p-6"
              >
                {/* Cycle Header */}
                <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-4 border-b border-border gap-2">
                  <div className="flex items-center gap-2.5">
                    <span className="w-2.5 h-2.5 rounded-full bg-emerald-500"></span>
                    <h3 className="text-sm font-bold text-text-primary">
                      {formatCycleRange(cycle.cycleStartAt, cycle.cycleEndAt)}
                    </h3>
                  </div>
                  <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-emerald-50 text-emerald-700 border border-emerald-200 self-start sm:self-auto">
                    {cycle.isComplete ? 'Cycle Completed' : 'Archived Cycle'}
                  </span>
                </div>

                {/* Summary Cards */}
                <SummaryCards summary={cycle} />

                {/* Productivity Gauge */}
                <ProductivityScore
                  score={cycle.productivityAvg || 0}
                  summaryText={cycle.aiDailySummary}
                />

                {/* Charts Grid */}
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                  <CategoryChart categoryBreakdown={cycle.categoryBreakdown || {}} />
                  <DomainTracker domainBreakdown={cycle.domainBreakdown || {}} />
                </div>
              </div>
            ))}
          </div>
        )}
      </main>

      {/* Footer */}
      <footer className="border-t border-border bg-surface py-4 text-center text-xs text-text-secondary mt-auto">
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
