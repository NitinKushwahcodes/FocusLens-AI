/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        bg: '#F7F8FA',
        surface: '#FFFFFF',
        'surface-alt': '#F0F1F5',
        border: '#E2E4EA',
        'text-primary': '#14161F',
        'text-secondary': '#6B7280',
        accent: {
          start: '#6366F1',
          end: '#8B5CF6',
        },
        category: {
          CODING: '#4338CA',        // deep indigo
          LEARNING: '#15803D',      // deep green
          WORK: '#0369A1',          // deep sky blue
          BROWSING: '#B45309',      // deep amber
          ENTERTAINMENT: '#B91C1C', // deep red
          OTHER: '#4B5563',         // slate gray
        }
      },
      boxShadow: {
        'card': '0 1px 3px 0 rgba(0, 0, 0, 0.05), 0 1px 2px -1px rgba(0, 0, 0, 0.05)',
        'modal': '0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 8px 10px -6px rgba(0, 0, 0, 0.1)',
      }
    },
  },
  plugins: [],
}
