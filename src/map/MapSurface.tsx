import { useEffect, useRef } from 'react';
import { useMapController } from './MapContext';

export function MapSurface({ mode, quality = 1 }: { mode: 'day' | 'night'; quality?: number }) {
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

  useEffect(() => {
    controller.setQuality(quality);
  }, [controller, quality]);

  return <canvas ref={ref} className="map-layer" aria-hidden />;
}
