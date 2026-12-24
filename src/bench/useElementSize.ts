import { useEffect, useState, type RefObject } from 'react';

export type Size = { w: number; h: number };

/** Tracks an element's content box so layout can be derived from it, not the window. */
export function useElementSize(ref: RefObject<HTMLElement | null>): Size {
  const [size, setSize] = useState<Size>({ w: 0, h: 0 });

  useEffect(() => {
    const el = ref.current;
    if (!el) return;

    const observer = new ResizeObserver(([entry]) => {
      const box = entry.contentRect;
      setSize({ w: box.width, h: box.height });
    });
    observer.observe(el);

    const box = el.getBoundingClientRect();
    setSize({ w: box.width, h: box.height });

    return () => observer.disconnect();
  }, [ref]);

  return size;
}
