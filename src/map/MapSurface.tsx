import { useEffect, useRef } from 'react';
import { useSettings } from '../settings';
import { useMapController } from './MapContext';

export function MapSurface({ mode }: { mode: 'day' | 'night' }) {
  const controller = useMapController();
  const { motion } = useSettings();
  const ref = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = ref.current;
    if (!canvas) return;

    controller.attachCanvas(canvas);
    const detachDrag = controller.attachDrag(canvas);

    return () => {
      detachDrag();
      controller.detach();
    };
  }, [controller]);

  useEffect(() => {
    controller.setPalette(mode);
  }, [controller, mode]);

  useEffect(() => {
    controller.setMotion(motion);
  }, [controller, motion]);

  return <canvas ref={ref} className="map-layer" />;
}
