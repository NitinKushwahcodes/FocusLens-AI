import React from 'react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell } from 'recharts';
import { Globe } from 'lucide-react';

export default function DomainTracker({ domainBreakdown = {} }) {
  const data = Object.entries(domainBreakdown)
    .filter(([_, minutes]) => Number(minutes) > 0)
    .map(([domain, minutes]) => ({
      domain: domain.length > 18 ? domain.substring(0, 18) + '...' : domain,
      fullDomain: domain,
      minutes: Number(minutes),
    }))
    .sort((a, b) => b.minutes - a.minutes)
    .slice(0, 7); // Top 7 domains

  const totalDomainMinutes = data.reduce((acc, curr) => acc + curr.minutes, 0);

  const CustomTooltip = ({ active, payload }) => {
    if (active && payload && payload.length) {
      const item = payload[0].payload;
      return (
        <div className="bg-surface border border-border px-3 py-2 rounded-lg shadow-md text-xs">
          <p className="font-semibold text-text-primary">{item.fullDomain}</p>
          <p className="text-text-secondary mt-1">
            <span className="font-bold text-text-primary">{item.minutes} min</span> active time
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
            <Globe size={18} />
          </div>
          <h3 className="font-bold text-text-primary text-base">Top Active Domains</h3>
        </div>
        <span className="text-xs text-text-secondary font-medium">
          Top {data.length} sites
        </span>
      </div>

      {data.length === 0 ? (
        <div className="flex-1 flex flex-col items-center justify-center py-10 text-text-secondary text-sm">
          <p>No domain logs available for this cycle yet.</p>
        </div>
      ) : (
        <div className="flex-1 w-full h-56">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart
              data={data}
              layout="vertical"
              margin={{ top: 5, right: 20, left: 40, bottom: 5 }}
            >
              <XAxis type="number" hide />
              <YAxis
                type="category"
                dataKey="domain"
                axisLine={false}
                tickLine={false}
                tick={{ fill: '#6B7280', fontSize: 11 }}
                width={85}
              />
              <Tooltip content={<CustomTooltip />} />
              <Bar dataKey="minutes" radius={[0, 6, 6, 0]} barSize={16}>
                {data.map((entry, index) => (
                  <Cell
                    key={`bar-cell-${index}`}
                    fill={index === 0 ? '#4338CA' : (index === 1 ? '#6366F1' : '#818CF8')}
                  />
                ))}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}
