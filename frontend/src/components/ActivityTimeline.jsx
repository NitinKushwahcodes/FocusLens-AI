import React from 'react';
import { ExternalLink, Image as ImageIcon, CheckCircle, Eye, Zap, Layers } from 'lucide-react';

const CATEGORY_STYLES = {
  CODING: { bg: '#EEF2FF', text: '#4338CA', border: '#C7D2FE' },
  LEARNING: { bg: '#F0FDF4', text: '#15803D', border: '#BBF7D0' },
  WORK: { bg: '#F0F9FF', text: '#0369A1', border: '#BAE6FD' },
  BROWSING: { bg: '#FFFBEB', text: '#B45309', border: '#FDE68A' },
  ENTERTAINMENT: { bg: '#FEF2F2', text: '#B91C1C', border: '#FECACA' },
  OTHER: { bg: '#F3F4F6', text: '#4B5563', border: '#E5E7EB' },
};

export default function ActivityTimeline({ items = [], onSelectScreenshot, apiBaseUrl = 'http://localhost:8080' }) {
  if (!items || items.length === 0) {
    return (
      <div className="bg-surface rounded-xl p-8 border border-border shadow-card text-center text-text-secondary">
        <Layers size={36} className="mx-auto mb-2 text-gray-300" />
        <h4 className="font-bold text-text-primary mb-1">No Activity Logs Yet</h4>
        <p className="text-xs max-w-sm mx-auto">
          Start browsing with the FocusLens Chrome extension active to capture real-time productivity signals.
        </p>
      </div>
    );
  }

  return (
    <div className="bg-surface rounded-xl p-6 border border-border shadow-card">
      <div className="flex items-center justify-between mb-5">
        <div className="flex items-center gap-2">
          <div className="p-1.5 rounded-md bg-indigo-50 text-indigo-600">
            <Layers size={18} />
          </div>
          <h3 className="font-bold text-text-primary text-base">Activity Timeline (Rolling Cycle)</h3>
        </div>
        <span className="text-xs text-text-secondary font-medium">
          {items.length >= 100 ? 'Showing latest 100 captures' : `${items.length} captures recorded`}
        </span>
      </div>

      <div className="space-y-4">
        {items.map((log) => {
          const style = CATEGORY_STYLES[log.category] || CATEGORY_STYLES.OTHER;
          const time = new Date(log.recordedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
          const thumbnailUrl = log.screenshotId ? `${apiBaseUrl}/api/screenshots/${log.screenshotId}` : null;

          return (
            <div
              key={log.id}
              className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 p-4 rounded-xl border border-border hover:border-gray-300 bg-surface transition-all"
            >
              {/* Left side: thumbnail + info */}
              <div className="flex items-start gap-3.5 flex-1 min-w-0">
                {/* Thumbnail / icon button */}
                {thumbnailUrl ? (
                  <button
                    onClick={() => onSelectScreenshot(log)}
                    className="relative w-16 h-12 rounded-lg overflow-hidden border border-border bg-gray-900 flex-shrink-0 group cursor-pointer hover:ring-2 hover:ring-indigo-500 transition-all"
                    title="Click to view full screenshot and AI signals"
                  >
                    <img
                      src={thumbnailUrl}
                      alt={log.pageTitle}
                      className="w-full h-full object-cover group-hover:scale-105 transition-transform"
                      loading="lazy"
                    />
                    <div className="absolute inset-0 bg-black/30 opacity-0 group-hover:opacity-100 flex items-center justify-center transition-opacity text-white">
                      <Eye size={14} />
                    </div>
                  </button>
                ) : (
                  <div className="w-16 h-12 rounded-lg border border-border bg-surface-alt flex items-center justify-center text-text-secondary flex-shrink-0">
                    <ImageIcon size={18} />
                  </div>
                )}

                {/* Activity details */}
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2 mb-1 flex-wrap">
                    <span
                      className="px-2 py-0.5 rounded text-[11px] font-bold tracking-wide border uppercase"
                      style={{ backgroundColor: style.bg, color: style.text, borderColor: style.border }}
                    >
                      {log.category}
                    </span>

                    {log.isFocusedWork && (
                      <span className="inline-flex items-center gap-1 text-[10px] font-semibold text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded border border-emerald-200">
                        <CheckCircle size={10} /> Active Focus
                      </span>
                    )}

                    {log.isPassiveConsumption && (
                      <span className="text-[10px] font-semibold text-amber-700 bg-amber-50 px-2 py-0.5 rounded border border-amber-200">
                        Passive Consumption
                      </span>
                    )}

                    <span className="text-[11px] text-text-secondary">
                      {time}
                    </span>
                  </div>

                  <h4 className="font-bold text-text-primary text-sm truncate">
                    {log.pageTitle || log.domain}
                  </h4>

                  <p className="text-xs text-text-secondary mt-0.5 line-clamp-1">
                    {log.aiDescription || "Browsing web activity"}
                  </p>
                </div>
              </div>

              {/* Right side: Score badge & action */}
              <div className="flex sm:flex-col items-center sm:items-end justify-between w-full sm:w-auto gap-2 border-t sm:border-t-0 pt-2 sm:pt-0 border-gray-100">
                <div className="flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-surface-alt border border-border">
                  <Zap size={13} className="text-indigo-600" />
                  <span className="text-xs font-bold text-text-primary">
                    {log.productivityScore}
                  </span>
                  <span className="text-[10px] text-text-secondary uppercase">
                    pts
                  </span>
                </div>

                <div className="flex items-center gap-2 text-xs text-text-secondary">
                  <span className="text-[11px] text-gray-400">
                    {log.aiConfidence}% conf
                  </span>
                  <a
                    href={log.url}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="p-1 rounded hover:text-indigo-600 hover:bg-surface-alt transition-colors"
                    title="Open URL"
                  >
                    <ExternalLink size={13} />
                  </a>
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
