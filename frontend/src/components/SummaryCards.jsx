import React from 'react';
import { Clock, Award, FolderKanban, Globe } from 'lucide-react';

export default function SummaryCards({ summary }) {
  const activeMinutes = summary?.totalActiveMinutes || 0;
  const hours = Math.floor(activeMinutes / 60);
  const mins = activeMinutes % 60;
  const timeFormatted = hours > 0 ? `${hours}h ${mins}m` : `${mins}m`;

  const avgScore = summary?.productivityAvg || 0;
  const topCategory = summary?.topCategory || 'None';
  const topDomain = summary?.topDomain || 'None';

  const cards = [
    {
      label: 'Active Screen Time',
      value: timeFormatted,
      subtext: 'Current 24h rolling cycle',
      icon: Clock,
      color: 'text-indigo-600',
      bg: 'bg-indigo-50',
    },
    {
      label: 'Average Productivity',
      value: `${avgScore}%`,
      subtext: avgScore >= 75 ? 'Optimal Focus' : (avgScore >= 50 ? 'Moderate Focus' : 'Low Focus'),
      icon: Award,
      color: 'text-emerald-600',
      bg: 'bg-emerald-50',
    },
    {
      label: 'Top Category',
      value: topCategory,
      subtext: 'Highest time spent',
      icon: FolderKanban,
      color: 'text-sky-600',
      bg: 'bg-sky-50',
    },
    {
      label: 'Top Domain',
      value: topDomain,
      subtext: 'Primary work/app context',
      icon: Globe,
      color: 'text-purple-600',
      bg: 'bg-purple-50',
    },
  ];

  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      {cards.map((card, idx) => {
        const Icon = card.icon;
        return (
          <div
            key={idx}
            className="bg-surface rounded-xl p-5 border border-border shadow-card flex items-start justify-between transition-all hover:border-gray-300"
          >
            <div>
              <p className="text-xs font-semibold text-text-secondary uppercase tracking-wider mb-1">
                {card.label}
              </p>
              <h3 className="text-2xl font-bold text-text-primary mb-1">
                {card.value}
              </h3>
              <p className="text-xs text-text-secondary">
                {card.subtext}
              </p>
            </div>
            <div className={`p-3 rounded-lg ${card.bg} ${card.color}`}>
              <Icon size={22} />
            </div>
          </div>
        );
      })}
    </div>
  );
}
