import React from 'react';
import { Zap, ShieldCheck } from 'lucide-react';

export default function ProductivityScore({ score = 0, summaryText }) {
  // Clamp 0-100
  const normalizedScore = Math.max(0, Math.min(100, Math.round(score)));
  
  // Circumference for r=42 is 2 * PI * 42 ≈ 263.89
  const radius = 42;
  const circumference = 2 * Math.PI * radius;
  const strokeDashoffset = circumference - (normalizedScore / 100) * circumference;

  let scoreColor = '#B91C1C'; // Red
  let levelBadge = 'Distracted / Low Focus';
  let badgeBg = 'bg-red-50 text-red-700 border-red-200';

  if (normalizedScore >= 75) {
    scoreColor = '#4338CA'; // Indigo
    levelBadge = 'Deep Focus & High Flow';
    badgeBg = 'bg-indigo-50 text-indigo-700 border-indigo-200';
  } else if (normalizedScore >= 50) {
    scoreColor = '#15803D'; // Green
    levelBadge = 'Moderate Productivity';
    badgeBg = 'bg-emerald-50 text-emerald-700 border-emerald-200';
  }

  return (
    <div className="bg-surface rounded-xl p-6 border border-border shadow-card flex flex-col md:flex-row items-center justify-between gap-6">
      {/* Left Info */}
      <div className="flex-1 text-center md:text-left">
        <div className="flex items-center justify-center md:justify-start gap-2 mb-2">
          <div className="p-1.5 rounded-md bg-indigo-50 text-indigo-600">
            <Zap size={18} />
          </div>
          <h2 className="text-lg font-bold text-text-primary">
            Productivity Gauge
          </h2>
          <span className={`text-xs font-semibold px-2.5 py-0.5 rounded-full border ${badgeBg}`}>
            {levelBadge}
          </span>
        </div>
        <p className="text-sm text-text-secondary leading-relaxed max-w-xl">
          {summaryText || "Real-time score derived deterministically from 5 Vision AI engagement signals and verified domain rules."}
        </p>
        <div className="mt-3 flex items-center justify-center md:justify-start gap-4 text-xs text-text-secondary">
          <span className="flex items-center gap-1.5">
            <ShieldCheck size={14} className="text-emerald-600" />
            Deterministic Signal Combination
          </span>
          <span className="flex items-center gap-1.5">
            <span className="w-2 h-2 rounded-full bg-indigo-500"></span>
            Rolling 24h Window
          </span>
        </div>
      </div>

      {/* Ring Gauge */}
      <div className="relative flex items-center justify-center">
        <svg className="w-32 h-32 transform -rotate-90" viewBox="0 0 100 100">
          <circle
            cx="50"
            cy="50"
            r={radius}
            className="text-gray-100"
            strokeWidth="10"
            stroke="currentColor"
            fill="transparent"
          />
          <circle
            cx="50"
            cy="50"
            r={radius}
            stroke={scoreColor}
            strokeWidth="10"
            strokeDasharray={circumference}
            strokeDashoffset={strokeDashoffset}
            strokeLinecap="round"
            fill="transparent"
            className="transition-all duration-1000 ease-out"
          />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center">
          <span className="text-3xl font-extrabold text-text-primary">
            {normalizedScore}
          </span>
          <span className="text-[10px] font-semibold text-text-secondary uppercase tracking-wider">
            out of 100
          </span>
        </div>
      </div>
    </div>
  );
}
