import { useEffect, useState } from 'react';

/** Ticks on the second boundary so the clock never lags a second behind. */
export function useNow(): Date {
  const [now, setNow] = useState(() => new Date());

  useEffect(() => {
    let timer = 0;
    const schedule = () => {
      timer = window.setTimeout(() => {
        setNow(new Date());
        schedule();
      }, 1000 - (Date.now() % 1000) + 5);
    };
    schedule();
    return () => window.clearTimeout(timer);
  }, []);

  return now;
}

export function splitTime(date: Date): { time: string; meridiem: string } {
  const hours = date.getHours();
  const h = hours % 12 || 12;
  const minutes = String(date.getMinutes()).padStart(2, '0');
  return { time: `${h}:${minutes}`, meridiem: hours < 12 ? 'AM' : 'PM' };
}
