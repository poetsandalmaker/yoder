import { useEffect, useRef } from 'react';
import * as maplibregl from 'maplibre-gl';
import workerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?worker&url';
import { Protocol } from 'pmtiles';
import 'maplibre-gl/dist/maplibre-gl.css';
import { useSettings } from '../settings';
import { useMapController } from './MapContext';
import { buildStyle } from './style';

// v6 parses tiles in a worker; Vite has to bundle it or the style never finishes loading
maplibregl.setWorkerUrl(workerUrl);

let protocolAdded = false;
function ensureProtocol() {
  if (protocolAdded) return;
  maplibregl.addProtocol('pmtiles', new Protocol().tile);
  protocolAdded = true;
}

/** ?tiles=<archive> swaps the hosted tile server for a .pmtiles file, local or remote */
const tiles = new URLSearchParams(window.location.search).get('tiles');

export function MapSurface({ mode }: { mode: 'day' | 'night' }) {
  const controller = useMapController();
  const { motion } = useSettings();
  const ref = useRef<HTMLDivElement>(null);
  const mapRef = useRef<maplibregl.Map | null>(null);
  const nightRef = useRef(mode === 'night');

  useEffect(() => {
    ensureProtocol();
    const map = new maplibregl.Map({
      container: ref.current as HTMLElement,
      style: buildStyle({ night: nightRef.current, tiles }),
      center: controller.startCentre(),
      zoom: 15,
      bearing: 45,
      attributionControl: { compact: true },
    });

    // the compass owns bearing, so a rotate gesture would only fight it
    map.touchZoomRotate.disableRotation();

    map.on('error', (e: any) => console.warn('map error', e?.error ?? e));
    mapRef.current = map;
    controller.attach(map);

    return () => {
      controller.detach();
      map.remove();
      mapRef.current = null;
    };
  }, [controller]);

  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;
    const night = mode === 'night';
    if (nightRef.current === night) return;
    nightRef.current = night;
    map.setStyle(buildStyle({ night, tiles }));
    map.once('styledata', () => controller.styleReloaded());
  }, [controller, mode]);

  useEffect(() => {
    controller.setMotion(motion);
  }, [controller, motion]);

  return <div ref={ref} className="map-layer" />;
}
