import { useEffect, useRef } from 'react';
import { MapRail } from '../components/MapRail';
import { useMapController } from '../map/MapContext';
import './widgets.css';

type Props = {
  /** unused: the rail is always on the window's left edge */
  side?: 'left' | 'right';
  onExpand?: () => void;
};

export function NaviWidget({ onExpand }: Props) {
  const controller = useMapController();
  const ref = useRef<HTMLDivElement>(null);
  const pressOrigin = useRef<{ x: number; y: number } | null>(null);

  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    return controller.attachDrag(el);
  }, [controller]);

  return (
    <div
      ref={ref}
      className="w-navi"
      onPointerDown={(e) => {
        pressOrigin.current = { x: e.clientX, y: e.clientY };
      }}
      onPointerUp={(e) => {
        const origin = pressOrigin.current;
        pressOrigin.current = null;
        if (!origin || !onExpand) return;
        if ((e.target as HTMLElement).closest('.rail')) return;
        if (Math.hypot(e.clientX - origin.x, e.clientY - origin.y) < 10) onExpand();
      }}
    >
      {/* the rail hugs the window's left edge: the screen edge when the tile is
          on the left, the screen's centre line when it is on the right */}
      <MapRail side="left" />
    </div>
  );
}
