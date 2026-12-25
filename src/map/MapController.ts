import { palettes, type MapPalette } from './palettes';
import { renderMap, WORLD_SKEW, type Camera, type Focus } from './renderMap';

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

const MODES: ViewMode[] = ['north', 'bearing', '3d'];
const PITCH_3D = 52;
const GLIDE_SECONDS = 0.55;
const SPEED = 82;

const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));
const easeOut = (t: number) => 1 - Math.pow(1 - t, 3);

/** shortest way round the circle, so 350° to 10° does not sweep the long way */
function turnToward(from: number, to: number, k: number): number {
  const delta = ((to - from + 540) % 360) - 180;
  if (Math.abs(delta) < 0.01) return to;
  return from + delta * k;
}

/**
 * Owns the single map and the simulated vehicle. This is the dummy map: a canvas renderer
 * standing in for the real one, so the mockup carries no map dependency, no network and no
 * WebGL. Both the widget view and the fullscreen map read from this one instance; the navi tile
 * is a window onto it, and the car is drawn at that window's centre.
 */
export class MapController {
  private canvas: HTMLCanvasElement | null = null;
  private ctx: CanvasRenderingContext2D | null = null;

  private camera: Camera = { x: 1240, y: 2860, zoom: 1, heading: 268 };
  private vehicle = { x: 1240, y: 2860, heading: 268 };
  private pitch = 0;

  private mode: ViewMode = 'bearing';
  private centred = true;
  private motion = true;
  private palette: MapPalette = palettes.day;

  private glide: { from: [number, number]; t: number } | null = null;
  private focus: Focus | null = null;
  private naviTap: (() => void) | null = null;
  private dragged = false;

  private frame = 0;
  private last = 0;
  private ui: MapUi = { mode: 'bearing', centred: true, zoom: 1, bearing: 268, heading: 268 };
  private listeners = new Set<() => void>();

  getUi = () => this.ui;

  subscribe = (listener: () => void) => {
    this.listeners.add(listener);
    return () => {
      this.listeners.delete(listener);
    };
  };

  attachCanvas(canvas: HTMLCanvasElement | null) {
    if (this.canvas === canvas) return;
    this.canvas = canvas;
    this.ctx = canvas ? canvas.getContext('2d') : null;
    if (canvas) this.start();
    else this.stop();
  }

  detach() {
    this.stop();
    this.canvas = null;
    this.ctx = null;
  }

  setPalette(name: 'day' | 'night') {
    this.palette = palettes[name];
  }

  setMotion(on: boolean) {
    this.motion = on;
  }

  /** the window the map should centre itself in: the navi widget, or the whole screen */
  focusOn(element: HTMLElement | null) {
    if (!element || !this.canvas) {
      this.focus = null;
      return;
    }

    const box = element.getBoundingClientRect();
    const base = this.canvas.getBoundingClientRect();
    const scale = base.width / (this.canvas.clientWidth || 1) || 1;

    this.focus = {
      x: (box.left - base.left) / scale,
      y: (box.top - base.top) / scale,
      w: box.width / scale,
      h: box.height / scale,
    };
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
    this.syncUi();
  }

  recenter() {
    this.centred = true;
    this.glide = { from: [this.camera.x, this.camera.y], t: 0 };
    this.syncUi();
  }

  zoomBy(factor: number) {
    this.camera.zoom = clamp(this.camera.zoom * factor, 0.45, 2.6);
    this.syncUi();
  }

  attachDrag(el: HTMLElement): () => void {
    let pointerId: number | null = null;
    let lastX = 0;
    let lastY = 0;

    const onDown = (e: PointerEvent) => {
      if (e.button !== 0 && e.pointerType === 'mouse') return;
      pointerId = e.pointerId;
      lastX = e.clientX;
      lastY = e.clientY;
      this.dragged = false;
      try {
        el.setPointerCapture(e.pointerId);
      } catch {
        /* pointer already released */
      }
    };

    const onMove = (e: PointerEvent) => {
      if (pointerId !== e.pointerId) return;

      // the stage may be scaled to fit the bench, so undo that too
      const scale = el.getBoundingClientRect().width / (el.clientWidth || 1) || 1;
      const dx = (e.clientX - lastX) / scale;
      const dy = (e.clientY - lastY) / scale;
      lastX = e.clientX;
      lastY = e.clientY;
      if (Math.abs(dx) + Math.abs(dy) > 1) {
        this.dragged = true;
        this.centred = false;
        this.glide = null;
      }

      // screen delta -> world delta, undoing the heading rotation
      const rad = (this.camera.heading * Math.PI) / 180 - WORLD_SKEW;
      const wx = dx * Math.cos(rad) - dy * Math.sin(rad);
      const wy = dx * Math.sin(rad) + dy * Math.cos(rad);
      this.camera.x -= wx / this.camera.zoom;
      this.camera.y -= wy / this.camera.zoom;
    };

    const onUp = (e: PointerEvent) => {
      if (pointerId !== e.pointerId) return;
      pointerId = null;
      try {
        if (el.hasPointerCapture(e.pointerId)) el.releasePointerCapture(e.pointerId);
      } catch {
        /* pointer already released */
      }
      this.syncUi();
    };

    const onWheel = (e: WheelEvent) => {
      e.preventDefault();
      this.zoomBy(e.deltaY < 0 ? 1.12 : 1 / 1.12);
    };

    const onClick = (e: MouseEvent) => {
      const focus = this.focus;
      if (this.dragged || !focus || !this.naviTap) return;
      const box = el.getBoundingClientRect();
      const scale = box.width / (el.clientWidth || 1) || 1;
      const x = (e.clientX - box.left) / scale;
      const y = (e.clientY - box.top) / scale;
      if (x >= focus.x && x <= focus.x + focus.w && y >= focus.y && y <= focus.y + focus.h) {
        this.naviTap();
      }
    };

    el.addEventListener('pointerdown', onDown);
    el.addEventListener('pointermove', onMove);
    el.addEventListener('pointerup', onUp);
    el.addEventListener('pointercancel', onUp);
    el.addEventListener('wheel', onWheel, { passive: false });
    el.addEventListener('click', onClick);

    return () => {
      el.removeEventListener('pointerdown', onDown);
      el.removeEventListener('pointermove', onMove);
      el.removeEventListener('pointerup', onUp);
      el.removeEventListener('pointercancel', onUp);
      el.removeEventListener('wheel', onWheel);
      el.removeEventListener('click', onClick);
    };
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

    const dt = this.last ? Math.min(0.05, (now - this.last) / 1000) : 0;
    this.last = now;

    if (this.motion) this.advance(dt);
    this.ease(dt);

    if (this.centred) {
      let target: [number, number] = [this.vehicle.x, this.vehicle.y];
      if (this.glide) {
        this.glide.t = Math.min(1, this.glide.t + dt / GLIDE_SECONDS);
        const k = easeOut(this.glide.t);
        target = [
          this.glide.from[0] + (target[0] - this.glide.from[0]) * k,
          this.glide.from[1] + (target[1] - this.glide.from[1]) * k,
        ];
        if (this.glide.t >= 1) this.glide = null;
      }
      this.camera.x = target[0];
      this.camera.y = target[1];
    }

    this.draw();
    this.syncUi();
  };

  /** a car that keeps driving, so the map is a moving map and not a still one */
  private advance(dt: number) {
    const t = performance.now();
    const heading = 268 + Math.sin(t / 16000) * 20 + Math.sin(t / 4300) * 7;
    this.vehicle.heading = ((heading % 360) + 360) % 360;

    const rad = (this.vehicle.heading * Math.PI) / 180;
    this.vehicle.x += Math.cos(rad) * SPEED * dt;
    this.vehicle.y += Math.sin(rad) * SPEED * dt;
  }

  private step(dt: number) {
    return this.motion ? Math.min(1, dt * 4.5) : 1;
  }

  private ease(dt: number) {
    const k = this.step(dt);
    const bearingTarget = this.mode === 'north' ? 0 : this.vehicle.heading;
    const pitchTarget = this.mode === '3d' ? PITCH_3D : 0;

    this.camera.heading = turnToward(this.camera.heading, bearingTarget, k);
    this.pitch += (pitchTarget - this.pitch) * k;
  }

  private draw() {
    const { canvas: c, ctx } = this;
    if (!c || !ctx) return;

    const quality = c.getBoundingClientRect().width / (c.clientWidth || 1) || 1;
    const dpr = Math.min(Math.max(0.5, (window.devicePixelRatio || 1) * quality), 3);
    const w = c.clientWidth;
    const h = c.clientHeight;
    if (!w || !h) return;

    const pw = Math.round(w * dpr);
    const ph = Math.round(h * dpr);
    if (c.width !== pw || c.height !== ph) {
      c.width = pw;
      c.height = ph;
    }

    renderMap(ctx, {
      cam: this.camera,
      width: w,
      height: h,
      dpr,
      palette: this.palette,
      focus: this.focus,
      pitch: this.pitch,
    });
  }

  private syncUi() {
    const bearing = Math.round(((this.camera.heading % 360) + 360) % 360);
    const heading = Math.round(this.vehicle.heading);
    const zoom = Math.round(this.camera.zoom * 100) / 100;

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
