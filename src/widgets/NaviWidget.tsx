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

  useEffect(() => {
    const el = ref.current;
    if (!el) return;

    // the tile is a window onto the map behind the UI, so it tells the camera where it is and
    // lets the map's own gestures through; a tap on the map inside it opens the full view
    controller.focusOn(el);
    controller.setNaviTap(onExpand ?? null);

    const observer = new ResizeObserver(() => controller.focusOn(el));
    observer.observe(el);

    return () => {
      observer.disconnect();
      controller.setNaviTap(null);
      controller.focusOn(null);
    };
  }, [controller, onExpand]);

  return (
    <div ref={ref} className="w-navi">
      {/* the rail hugs the window's left edge: the screen edge when the tile is
          on the left, the screen's centre line when it is on the right */}
      <MapRail side="left" />
    </div>
  );
}
