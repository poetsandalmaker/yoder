import { palettes, type MapPalette } from './palettes';
import { renderMap, WORLD_SKEW, type Camera } from './renderMap';

export type MapUi = { compass: string; zoom: number; following: boolean };

const WINDS = ['N', 'NE', 'E', 'SE', 'S', 'SW', 'W', 'NW'];
const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));

/**
 * Owns the single map camera. Both the widget view and the fullscreen map read
 * from this one instance; the navi tile is a clip over the same canvas, not a
 * second map.
 */
export class MapController {
  readonly camera: Camera = { x: 1240, y: 2860, zoom: 1, heading: 268 };

  private following = true;
  private ui: MapUi = { compass: 'W', zoom: 1, following: true };
  private listeners = new Set<() => void>();
  private canvas: HTMLCanvasElement | null = null;
  private ctx: CanvasRenderingContext2D | null = null;
  private palette: MapPalette = palettes.day;
  private frame = 0;
  private last = 0;
  private pausedUntil = 0;
  private quality = 1;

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

  /**
   * Visual scale of the stage against its design size. Used for the backing-store
   * resolution and to convert screen drag deltas back into design pixels.
   */
  setQuality(quality: number) {
    this.quality = quality;
  }

  setPalette(name: 'day' | 'night') {
    this.palette = palettes[name];
  }

  zoomBy(factor: number) {
    this.camera.zoom = clamp(this.camera.zoom * factor, 0.45, 2.2);
    this.syncUi();
  }

  recenter() {
    this.following = true;
    this.pausedUntil = 0;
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
      try {
        el.setPointerCapture(e.pointerId);
      } catch {
        /* pointer already released */
      }
      this.following = false;
      this.syncUi();
    };

    const onMove = (e: PointerEvent) => {
      if (pointerId !== e.pointerId) return;
      // the stage may be scaled to fit the bench, so undo that too
      const scale = this.quality || 1;
      const dx = (e.clientX - lastX) / scale;
      const dy = (e.clientY - lastY) / scale;
      lastX = e.clientX;
      lastY = e.clientY;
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
      this.following = true;
      this.pausedUntil = performance.now() + 4500;
      this.syncUi();
    };

    const onWheel = (e: WheelEvent) => {
      e.preventDefault();
      this.zoomBy(e.deltaY < 0 ? 1.12 : 1 / 1.12);
    };

    el.addEventListener('pointerdown', onDown);
    el.addEventListener('pointermove', onMove);
    el.addEventListener('pointerup', onUp);
    el.addEventListener('pointercancel', onUp);
    el.addEventListener('wheel', onWheel, { passive: false });

    return () => {
      el.removeEventListener('pointerdown', onDown);
      el.removeEventListener('pointermove', onMove);
      el.removeEventListener('pointerup', onUp);
      el.removeEventListener('pointercancel', onUp);
      el.removeEventListener('wheel', onWheel);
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

  private tick = (t: number) => {
    this.frame = requestAnimationFrame(this.tick);
    const dt = this.last ? Math.min(0.05, (t - this.last) / 1000) : 0;
    this.last = t;

    if (this.following && t >= this.pausedUntil) {
      const heading = 268 + Math.sin(t / 16000) * 20 + Math.sin(t / 4300) * 7;
      this.camera.heading = heading;
      const speed = 82;
      this.camera.x += Math.cos((heading * Math.PI) / 180) * speed * dt;
      this.camera.y += Math.sin((heading * Math.PI) / 180) * speed * dt;
    }

    this.draw();
    this.syncUi();
  };

  private draw() {
    const { canvas: c, ctx } = this;
    if (!c || !ctx) return;

    const dpr = Math.min(Math.max(0.5, (window.devicePixelRatio || 1) * this.quality), 3);
    const w = c.clientWidth;
    const h = c.clientHeight;
    if (!w || !h) return;

    const pw = Math.round(w * dpr);
    const ph = Math.round(h * dpr);
    if (c.width !== pw || c.height !== ph) {
      c.width = pw;
      c.height = ph;
    }

    renderMap(ctx, { cam: this.camera, width: w, height: h, dpr, palette: this.palette });
  }

  private syncUi() {
    const deg = ((this.camera.heading % 360) + 360) % 360;
    const compass = WINDS[Math.round(deg / 45) % 8];
    const zoom = Math.round(this.camera.zoom * 100) / 100;

    if (compass === this.ui.compass && zoom === this.ui.zoom && this.following === this.ui.following) return;

    this.ui = { compass, zoom, following: this.following };
    for (const listener of this.listeners) listener();
  }
}
