import { createContext, useContext, useSyncExternalStore } from 'react';
import type { MapController } from './MapController';

export const MapContext = createContext<MapController | null>(null);

export function useMapController(): MapController {
  const controller = useContext(MapContext);
  if (!controller) throw new Error('useMapController must be used inside <MapContext value={...}>');
  return controller;
}

export function useMapUi() {
  const controller = useMapController();
  return useSyncExternalStore(controller.subscribe, controller.getUi);
}
