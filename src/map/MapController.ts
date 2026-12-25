import * as maplibregl from 'maplibre-gl';

/**
 * Three states of the map, cycled by the compass: north up, the car's heading up, and the same
 * heading with pitch. Toyota's order, and it only makes sense in that order — 3D is the heading
 * view with a tilt, so leaving 3D should return to plain heading up.
 */
export type ViewMode = 'north' | 'bearing' | '3d';

export type MapUi = {
  mode: ViewMode;
  /** the camera is on the vehicle; false once the driver pans away */
  centred: boolean;
  zoom: number;
  /** how far the map is turned from north, for the compass needle */
  bearing: number;
  heading: number;
};

type Rect = { x: number; y: number; w: number; h: number };

const MODES: ViewMode[] = ['north', 'bearing', '3d'];
const PITCH_3D = 52;
const GLIDE_SECONDS = 0.55;
const START = { lng: -122.4192, lat: 37.7793 };

const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));
const easeOut = (t: number) => 1 - Math.pow(1 - t, 3);

/** shortest way round the circle, so 350° to 10° does not sweep the long way */
function turnToward(from: number, to: number, k: number): number {
  let delta = ((to - from + 540) % 360) - 180;
  if (Math.abs(delta) < 0.01) return to;
  return from + delta * k;
}

/**
 * Owns the one map instance and the simulated vehicle. The camera is driven by hand rather than
 * by MapLibre's easing, because the view mode decides bearing and pitch every frame and an
 * in-flight ease would be overwritten anyway.
 */
export class MapController {
  private map: maplibregl.Map | null = null;
  private marker: maplibregl.Marker | null = null;

  private mode: ViewMode = 'bearing';
  private centred = true;
  private motion = true;

  private vehicle = { ...START, heading: 45 };
  private view = { bearing: 45, pitch: 0 };
  private zoom = 15;
  private zoomTarget = 15;
  private zooming = false;

  private glide: { from: [number, number]; t: number } | null = null;
  private focus: Rect | null = null;
  private naviTap: (() => void) | null = null;

  private frame = 0;
  private last = 0;
  private ui: MapUi = { mode: 'bearing', centred: true, zoom: 15, bearing: 45, heading: 45 };
  private listeners = new Set<() => void>();

  getUi = () => this.ui;

  subscribe = (listener: () => void) => {
    this.listeners.add(listener);
    return () => {
      this.listeners.delete(listener);
    };
  };

  startCentre = (): [number, number] => [this.vehicle.lng, this.vehicle.lat];

  attach(map: maplibregl.Map) {
    this.map = map;
    this.zoom = this.zoomTarget = map.getZoom();
    this.view.bearing = map.getBearing();

    this.marker = new maplibregl.Marker({ element: carMarker(), rotationAlignment: 'map' })
      .setLngLat([this.vehicle.lng, this.vehicle.lat])
      .setRotation(this.vehicle.heading)
      .addTo(map);

    map.on('click', this.onClick);
    map.on('zoom', this.onZoom);
    map.on('dragstart', this.onDragStart);

    this.applyPadding();
    this.setExtrusion();
    this.start();
  }

  detach() {
    this.stop();
    this.marker?.remove();
    this.marker = null;
    this.map = null;
  }

  /** the style was replaced, so layers that carry our own state need it applied again */
  styleReloaded() {
    this.setExtrusion();
  }

  setMotion(on: boolean) {
    this.motion = on;
  }

  /** the window the map should centre itself in: the navi widget, or the whole screen */
  focusOn(element: HTMLElement | null) {
    const map = this.map;
    if (!map || !element) {
      this.focus = null;
      this.applyPadding();
      return;
    }

    const box = element.getBoundingClientRect();
    const base = map.getContainer().getBoundingClientRect();
    const scale = base.width / map.getContainer().clientWidth || 1;

    this.focus = {
      x: (box.left - base.left) / scale,
      y: (box.top - base.top) / scale,
      w: box.width / scale,
      h: box.height / scale,
    };
    this.applyPadding();
  }

  setNaviTap(handler: (() => void) | null) {
    this.naviTap = handler;
  }

  /** the compass: recentre first if the driver has panned away, then walk the view modes */
  compassPress() {
    if (!this.centred) {
      this.recenter();
      return;
    }
    this.mode = MODES[(MODES.indexOf(this.mode) + 1) % MODES.length];
    this.setExtrusion();
    this.syncUi();
  }

  recenter() {
    const map = this.map;
    this.centred = true;
    this.glide = map ? { from: [map.getCenter().lng, map.getCenter().lat], t: 0 } : null;
    this.syncUi();
  }

  zoomBy(factor: number) {
    const map = this.map;
    if (!map) return;
    const next = clamp(map.getZoom() * factor, 3, 18);
    if (this.centred) {
      this.zoomTarget = next;
      this.zooming = true;
    } else {
      map.zoomTo(next, { duration: this.motion ? 260 : 0 });
    }
  }

  private onClick = (event: maplibregl.MapMouseEvent) => {
    const focus = this.focus;
    if (!focus || !this.naviTap) return;
    const { x, y } = event.point;
    const inside = x >= focus.x && x <= focus.x + focus.w && y >= focus.y && y <= focus.y + focus.h;
    if (inside) this.naviTap();
  };

  private onZoom = () => {
    const map = this.map;
    if (!map || this.zooming) return;
    this.zoom = this.zoomTarget = map.getZoom();
  };

  private onDragStart = () => {
    if (!this.centred) return;
    this.centred = false;
    this.glide = null;
    this.syncUi();
  };

  private setExtrusion() {
    const map = this.map;
    if (!map) return;
    const on = this.mode === '3d';
    const show = (id: string, visible: boolean) => {
      if (map.getLayer(id)) map.setLayoutProperty(id, 'visibility', visible ? 'visible' : 'none');
    };
    show('building-3d', on);
    show('building', !on);
    show('building-top', !on);
  }

  private applyPadding() {
    const map = this.map;
    if (!map) return;

    const focus = this.focus;
    if (!focus) {
      const credit = map.getContainer().querySelector<HTMLElement>('.maplibregl-ctrl-bottom-right');
      if (credit) {
        credit.style.right = '0px';
        credit.style.bottom = '0px';
      }
      map.setPadding({ top: 0, bottom: 0, left: 0, right: 0 });
      return;
    }

    // padding shifts the centre to the middle of what is left, so the widget gets the car
    const w = map.getContainer().clientWidth;
    const h = map.getContainer().clientHeight;

    // the attribution belongs to the map, so it follows the window the map is drawn in
    const credit = map.getContainer().querySelector<HTMLElement>('.maplibregl-ctrl-bottom-right');
    if (credit) {
      credit.style.right = `${Math.max(0, w - (focus.x + focus.w))}px`;
      credit.style.bottom = `${Math.max(0, h - (focus.y + focus.h))}px`;
    }

    map.setPadding({
      left: focus.x,
      top: focus.y,
      right: Math.max(0, w - (focus.x + focus.w)),
      bottom: Math.max(0, h - (focus.y + focus.h)),
    });
  }

  private start() {
    if (this.frame) return;
    this.last = 0;
    this.frame = requestAnimationFrame(this.tick);
  }

  private stop() {
    cancelAnimationFrame(this.frame);
    this.frame = 0;
  }

  private tick = (now: number) => {
    this.frame = requestAnimationFrame(this.tick);
    const map = this.map;
    if (!map) return;

    const dt = this.last ? Math.min(0.05, (now - this.last) / 1000) : 0;
    this.last = now;

    this.advance(dt);
    this.ease(dt);

    if (!this.centred) {
      if (this.zooming) {
        this.zoom += (this.zoomTarget - this.zoom) * this.step(dt);
        if (Math.abs(this.zoomTarget - this.zoom) < 0.002) {
          this.zoom = this.zoomTarget;
          this.zooming = false;
        }
      }
      this.syncUi();
      return;
    }

    let centre: [number, number] = [this.vehicle.lng, this.vehicle.lat];
    if (this.glide) {
      this.glide.t = Math.min(1, this.glide.t + dt / GLIDE_SECONDS);
      const k = easeOut(this.glide.t);
      centre = [
        this.glide.from[0] + (centre[0] - this.glide.from[0]) * k,
        this.glide.from[1] + (centre[1] - this.glide.from[1]) * k,
      ];
      if (this.glide.t >= 1) this.glide = null;
    }

    const camera: maplibregl.CameraOptions = {
      center: centre,
      bearing: this.view.bearing,
      pitch: this.view.pitch,
    };
    if (this.zooming) camera.zoom = this.zoom;
    map.jumpTo(camera);

    this.marker?.setLngLat([this.vehicle.lng, this.vehicle.lat]).setRotation(this.vehicle.heading);
    this.syncUi();
  };

  private step(dt: number) {
    return this.motion ? Math.min(1, dt * 4.5) : 1;
  }

  /** a car that keeps driving, so the map is a moving map and not a still one */
  private advance(dt: number) {
    const t = performance.now();
    const heading = 268 + Math.sin(t / 16000) * 20 + Math.sin(t / 4300) * 7;
    this.vehicle.heading = ((heading % 360) + 360) % 360;

    const metres = (72 / 3.6) * dt;
    const rad = (this.vehicle.heading * Math.PI) / 180;
    this.vehicle.lat += (metres * Math.cos(rad)) / 111320;
    this.vehicle.lng +=
      (metres * Math.sin(rad)) / (111320 * Math.cos((this.vehicle.lat * Math.PI) / 180));
  }

  private ease(dt: number) {
    const k = this.step(dt);
    const bearingTarget = this.mode === 'north' ? 0 : this.vehicle.heading;
    const pitchTarget = this.mode === '3d' ? PITCH_3D : 0;

    this.view.bearing = turnToward(this.view.bearing, bearingTarget, k);
    this.view.pitch += (pitchTarget - this.view.pitch) * k;
  }

  private syncUi() {
    const map = this.map;
    const bearing = Math.round(this.view.bearing);
    const heading = Math.round(this.vehicle.heading);
    const zoom = Math.round((map?.getZoom() ?? this.zoom) * 100) / 100;

    const ui = this.ui;
    if (
      ui.mode === this.mode &&
      ui.centred === this.centred &&
      ui.zoom === zoom &&
      ui.bearing === bearing &&
      ui.heading === heading
    ) {
      return;
    }

    this.ui = { mode: this.mode, centred: this.centred, zoom, bearing, heading };
    for (const listener of this.listeners) listener();
  }
}

/** the vehicle: an arrow that turns with the map, so it always points where the car is going */
function carMarker(): HTMLElement {
  const el = document.createElement('div');
  el.className = 'map-car';
  el.innerHTML =
    '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2 L20 21 L12 16.4 L4 21 Z"/></svg>';
  return el;
}
