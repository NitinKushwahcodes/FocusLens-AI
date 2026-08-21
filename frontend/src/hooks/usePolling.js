import { useEffect, useRef } from 'react';

/**
 * usePolling hook:
 * Executes `fetchFn` immediately on mount, then repeatedly every `intervalMs`.
 * Correctly cleans up the interval on component unmount or when `intervalMs` changes.
 *
 * @param {Function} fetchFn - Async or sync callback function to execute on each poll
 * @param {number} intervalMs - Polling interval in milliseconds (e.g. 30000 for 30s)
 */
export function usePolling(fetchFn, intervalMs = 30000) {
  const savedCallback = useRef(fetchFn);

  useEffect(() => {
    savedCallback.current = fetchFn;
  }, [fetchFn]);

  useEffect(() => {
    if (intervalMs === null || intervalMs <= 0) return;

    // Run immediately on mount
    savedCallback.current();

    const id = setInterval(() => {
      savedCallback.current();
    }, intervalMs);

    return () => clearInterval(id);
  }, [intervalMs]);
}

export default usePolling;
