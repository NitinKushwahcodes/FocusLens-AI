import React from 'react';
import { X, ExternalLink, Clock, ShieldAlert, Cpu } from 'lucide-react';

export default function ScreenshotViewer({ item, onClose, apiBaseUrl = 'http://localhost:8080' }) {
  if (!item) return null;

  const imageUrl = item.screenshotId
    ? `${apiBaseUrl}/api/screenshots/${item.screenshotId}`
    : null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-fade-in">
      <div
        className="bg-surface rounded-2xl border border-border shadow-modal max-w-3xl w-full overflow-hidden flex flex-col max-h-[90vh]"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Modal Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-border bg-surface">
          <div className="flex items-center gap-3">
            <span className="px-2.5 py-1 rounded-md text-xs font-bold text-white uppercase tracking-wider"
              style={{
                backgroundColor: item.category === 'CODING' ? '#4338CA' :
                  item.category === 'LEARNING' ? '#15803D' :
                  item.category === 'WORK' ? '#0369A1' :
                  item.category === 'BROWSING' ? '#B45309' :
                  item.category === 'ENTERTAINMENT' ? '#B91C1C' : '#4B5563'
              }}
            >
              {item.category}
            </span>
            <h3 className="font-bold text-text-primary text-base truncate max-w-md">
              {item.pageTitle || item.domain}
            </h3>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-lg text-text-secondary hover:text-text-primary hover:bg-surface-alt transition-colors"
          >
            <X size={20} />
          </button>
        </div>

        {/* Modal Body */}
        <div className="p-6 overflow-y-auto space-y-4">
          {/* Screenshot Image Frame */}
          <div className="rounded-xl border border-border bg-gray-900 overflow-hidden flex items-center justify-center min-h-[260px] max-h-[440px]">
            {imageUrl ? (
              <img
                src={imageUrl}
                alt={item.pageTitle}
                className="max-h-[440px] w-auto object-contain"
                loading="lazy"
              />
            ) : (
              <div className="text-gray-400 text-sm flex flex-col items-center gap-2 py-12">
                <ShieldAlert size={28} />
                <span>No screenshot stored for this capture</span>
              </div>
            )}
          </div>

          {/* AI Signals Extracted */}
          <div className="bg-surface-alt rounded-xl p-4 border border-border/60">
            <div className="flex items-center gap-2 mb-2">
              <Cpu size={16} className="text-indigo-600" />
              <h4 className="text-xs font-bold uppercase tracking-wider text-text-primary">
                Gemini Vision 5-Signal Extraction
              </h4>
            </div>
            <p className="text-sm font-medium text-text-primary mb-3">
              "{item.aiDescription}"
            </p>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 text-xs">
              <div className="bg-surface p-2.5 rounded-lg border border-border">
                <span className="text-text-secondary block text-[10px]">Focused Work</span>
                <span className={`font-bold ${item.isFocusedWork ? 'text-emerald-700' : 'text-gray-500'}`}>
                  {item.isFocusedWork ? 'Yes (Active)' : 'No'}
                </span>
              </div>
              <div className="bg-surface p-2.5 rounded-lg border border-border">
                <span className="text-text-secondary block text-[10px]">Passive Feed</span>
                <span className={`font-bold ${item.isPassiveConsumption ? 'text-amber-700' : 'text-gray-500'}`}>
                  {item.isPassiveConsumption ? 'Yes (Watching)' : 'No'}
                </span>
              </div>
              <div className="bg-surface p-2.5 rounded-lg border border-border">
                <span className="text-text-secondary block text-[10px]">AI Confidence</span>
                <span className="font-bold text-text-primary">
                  {item.aiConfidence}%
                </span>
              </div>
              <div className="bg-surface p-2.5 rounded-lg border border-border">
                <span className="text-text-secondary block text-[10px]">Score Impact</span>
                <span className="font-bold text-indigo-700">
                  {item.productivityScore} pts ({item.scoreSource})
                </span>
              </div>
            </div>

            {item.keywords && item.keywords.length > 0 && (
              <div className="mt-3 flex flex-wrap gap-1.5">
                {item.keywords.map((kw, i) => (
                  <span key={i} className="px-2 py-0.5 rounded bg-surface border border-border text-[11px] text-text-secondary font-medium">
                    #{kw}
                  </span>
                ))}
              </div>
            )}
          </div>

          {/* URL / Metadata */}
          <div className="flex flex-wrap items-center justify-between text-xs text-text-secondary pt-2">
            <a
              href={item.url}
              target="_blank"
              rel="noopener noreferrer"
              className="flex items-center gap-1 text-indigo-600 hover:underline truncate max-w-md font-medium"
            >
              <ExternalLink size={13} />
              {item.url}
            </a>
            <div className="flex items-center gap-1">
              <Clock size={13} />
              <span>{new Date(item.recordedAt).toLocaleString()}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
