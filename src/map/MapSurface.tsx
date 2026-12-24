import { useEffect, useRef } from 'react';
import { useMapController } from './MapContext';

export function MapSurface({ mode }: { mode: 'day' | 'night' }) {
  const controller = useMapController();
  const ref = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = ref.current;
    if (!canvas) return;
    controller.attachCanvas(canvas);
    const detachDrag = controller.attachDrag(canvas);
    return () => {
      detachDrag();
      controller.attachCanvas(null);
    };
  }, [controller]);

  useEffect(() => {
    controller.setPalette(mode);
  }, [controller, mode]);

  return <canvas ref={ref} className="map-layer" aria-hidden />;
}
