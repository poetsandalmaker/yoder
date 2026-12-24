import { useEffect, useState } from 'react';
import type { ScreenFit } from './screen';

/** Scale that fits the target screen inside the window without distorting it. */
export function useStageScale(fit: ScreenFit): number {
  const [viewport, setViewport] = useState(() => ({
    w: window.innerWidth,
    h: window.innerHeight,
  }));

  useEffect(() => {
    const onResize = () => setViewport({ w: window.innerWidth, h: window.innerHeight });
    window.addEventListener('resize', onResize);
    window.addEventListener('orientationchange', onResize);
    return () => {
      window.removeEventListener('resize', onResize);
      window.removeEventListener('orientationchange', onResize);
    };
  }, []);

  if (fit.mode === 'fill') return 1;
  return Math.min(viewport.w / fit.w, viewport.h / fit.h);
}
