import React from 'react';
import { PieChart, Pie, Cell, ResponsiveContainer, Tooltip } from 'recharts';
import { PieChart as PieIcon } from 'lucide-react';

const CATEGORY_COLORS = {
  CODING: '#4338CA',        // deep indigo
  LEARNING: '#15803D',      // deep green
  WORK: '#0369A1',          // deep sky blue
  BROWSING: '#B45309',      // deep amber
  ENTERTAINMENT: '#B91C1C', // deep red
  OTHER: '#4B5563',         // slate gray
};

const CATEGORY_LABELS = {
  CODING: 'Coding & Dev',
  LEARNING: 'Education & Docs',
  WORK: 'Work & Productive',
  BROWSING: 'General Browsing',
  ENTERTAINMENT: 'Entertainment & Social',
  OTHER: 'Other Activity',
};

export default function CategoryChart({ categoryBreakdown = {} }) {
  const data = Object.entries(categoryBreakdown)
    .filter(([_, minutes]) => Number(minutes) > 0)
    .map(([category, minutes]) => ({
      name: CATEGORY_LABELS[category] || category,
      categoryKey: category,
      value: Number(minutes),
      color: CATEGORY_COLORS[category] || '#4B5563',
    }));

  const totalMinutes = data.reduce((acc, curr) => acc + curr.value, 0);

  const CustomTooltip = ({ active, payload }) => {
    if (active && payload && payload.length) {
      const item = payload[0].payload;
      const percent = totalMinutes > 0 ? Math.round((item.value / totalMinutes) * 100) : 0;
      return (
        <div className="bg-surface border border-border px-3 py-2 rounded-lg shadow-md text-xs">
          <p className="font-semibold text-text-primary flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: item.color }} />
            {item.name}
          </p>
          <p className="text-text-secondary mt-1">
            <span className="font-bold text-text-primary">{item.value} min</span> ({percent}%)
          </p>
        </div>
      );
    }
    return null;
  };

  return (
    <div className="bg-surface rounded-xl p-5 border border-border shadow-card flex flex-col h-full">
      <div className="flex items-center justify-between mb-4">
        <div className="flex items-center gap-2">
          <div className="p-1.5 rounded-md bg-indigo-50 text-indigo-600">
            <PieIcon size={18} />
          </div>
          <h3 className="font-bold text-text-primary text-base">Category Breakdown</h3>
        </div>
        <span className="text-xs text-text-secondary font-medium">
          {totalMinutes} total mins
        </span>
      </div>

      {data.length === 0 ? (
        <div className="flex-1 flex flex-col items-center justify-center py-10 text-text-secondary text-sm">
          <p>No category data recorded for this cycle yet.</p>
        </div>
      ) : (
        <div className="flex-1 flex flex-col lg:flex-row items-center gap-4">
          <div className="w-full lg:w-1/2 h-56 relative flex items-center justify-center">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Tooltip content={<CustomTooltip />} />
                <Pie
                  data={data}
                  cx="50%"
                  cy="50%"
                  innerRadius={55}
                  outerRadius={80}
                  paddingAngle={3}
                  dataKey="value"
                >
                  {data.map((entry, index) => (
                    <Cell
                      key={`cell-${index}`}
                      fill={entry.color}
                      stroke="#FFFFFF"
                      strokeWidth={2}
                    />
                  ))}
                </Pie>
              </PieChart>
            </ResponsiveContainer>
            <div className="absolute flex flex-col items-center justify-center pointer-events-none">
              <span className="text-xs text-text-secondary uppercase font-semibold">Active</span>
              <span className="text-xl font-extrabold text-text-primary">{totalMinutes}m</span>
            </div>
          </div>

          {/* Legend */}
          <div className="w-full lg:w-1/2 flex flex-col gap-2">
            {data.map((item, idx) => {
              const percent = totalMinutes > 0 ? Math.round((item.value / totalMinutes) * 100) : 0;
              return (
                <div key={idx} className="flex items-center justify-between text-xs py-1 border-b border-gray-100 last:border-0">
                  <div className="flex items-center gap-2 truncate">
                    <span className="w-2.5 h-2.5 rounded-full flex-shrink-0" style={{ backgroundColor: item.color }} />
                    <span className="text-text-primary font-medium truncate">{item.name}</span>
                  </div>
                  <div className="flex items-center gap-2 flex-shrink-0 text-text-secondary">
                    <span className="font-semibold text-text-primary">{item.value}m</span>
                    <span className="text-[11px] text-gray-400">({percent}%)</span>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}
