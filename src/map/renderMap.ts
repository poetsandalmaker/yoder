import type { MapPalette } from './palettes';

export type Camera = { x: number; y: number; zoom: number; heading: number };

/** where the map should centre: the navi widget, or the whole screen */
export type Focus = { x: number; y: number; w: number; h: number };

const PITCH = 210;
export const WORLD_SKEW = 0.28;
const ROAD_W = 24;

const STREETS = [
  'Headquarters Dr',
  'Legacy Dr',
  'Preston Rd',
  'Gaylord Pkwy',
  'Warren Pkwy',
  'Parkwood Blvd',
  'Rolater Rd',
  'Communications Pkwy',
];

function frac(n: number) {
  return n - Math.floor(n);
}

function hash(i: number, j: number, salt = 0) {
  return frac(Math.sin(i * 127.1 + j * 311.7 + salt * 74.7) * 43758.5453);
}

const project = (cam: Camera, ox: number, oy: number, x: number, y: number) => {
  const rad = (-cam.heading * Math.PI) / 180 + WORLD_SKEW;
  const dx = (x - cam.x) * cam.zoom;
  const dy = (y - cam.y) * cam.zoom;
  return {
    x: ox + dx * Math.cos(rad) - dy * Math.sin(rad),
    y: oy + dx * Math.sin(rad) + dy * Math.cos(rad),
  };
};

function drawBlocks(ctx: CanvasRenderingContext2D, x0: number, y0: number, x1: number, y1: number, p: MapPalette) {
  const i0 = Math.floor(x0 / PITCH);
  const i1 = Math.ceil(x1 / PITCH);
  const j0 = Math.floor(y0 / PITCH);
  const j1 = Math.ceil(y1 / PITCH);
  const inset = ROAD_W / 2 + 2;

  for (let i = i0; i <= i1; i++) {
    for (let j = j0; j <= j1; j++) {
      const bx = i * PITCH + inset;
      const by = j * PITCH + inset;
      const bw = PITCH - inset * 2;
      const bh = PITCH - inset * 2;

      const roll = hash(i, j);
      const park = hash(i, j, 7) > 0.87;
      ctx.fillStyle = park ? p.park : roll > 0.66 ? p.landAlt : p.land;
      ctx.beginPath();
      ctx.roundRect(bx, by, bw, bh, 3);
      ctx.fill();

      if (park) continue;

      const count = 1 + Math.floor(hash(i, j, 3) * 3);
      for (let k = 0; k < count; k++) {
        const hx = hash(i, j, k * 5 + 1);
        const hy = hash(i, j, k * 5 + 2);
        const hw = 22 + hash(i, j, k * 5 + 3) * 62;
        const hh = 18 + hash(i, j, k * 5 + 4) * 54;
        ctx.fillStyle = p.building;
        ctx.beginPath();
        ctx.roundRect(bx + 8 + hx * (bw - hw - 16), by + 8 + hy * (bh - hh - 16), hw, hh, 2);
        ctx.fill();
      }
    }
  }
}

function drawRiver(ctx: CanvasRenderingContext2D, x0: number, x1: number, p: MapPalette) {
  const centre = (x: number) => 2900 + Math.sin(x / 1500) * 180 + Math.sin(x / 430) * 45;
  const halfWidth = (x: number) => 74 + Math.sin(x / 900) * 16;

  ctx.beginPath();
  for (let x = x0; x <= x1; x += 70) {
    const y = centre(x) - halfWidth(x);
    if (x === x0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  }
  for (let x = x1; x >= x0; x -= 70) {
    ctx.lineTo(x, centre(x) + halfWidth(x));
  }
  ctx.closePath();
  ctx.fillStyle = p.water;
  ctx.fill();
  ctx.strokeStyle = p.waterEdge;
  ctx.lineWidth = 3;
  ctx.stroke();
}

function drawRoads(ctx: CanvasRenderingContext2D, x0: number, y0: number, x1: number, y1: number, p: MapPalette) {
  const i0 = Math.floor(x0 / PITCH);
  const i1 = Math.ceil(x1 / PITCH);
  const j0 = Math.floor(y0 / PITCH);
  const j1 = Math.ceil(y1 / PITCH);

  const line = (x1p: number, y1p: number, x2p: number, y2p: number, width: number, casing: string, fill: string) => {
    ctx.strokeStyle = casing;
    ctx.lineWidth = width + 3;
    ctx.beginPath();
    ctx.moveTo(x1p, y1p);
    ctx.lineTo(x2p, y2p);
    ctx.stroke();
    ctx.strokeStyle = fill;
    ctx.lineWidth = width;
    ctx.stroke();
  };

  for (let i = i0; i <= i1; i++) {
    const major = ((i % 4) + 4) % 4 === 0;
    line(i * PITCH, y0, i * PITCH, y1, major ? 32 : ROAD_W, major ? p.majorCasing : p.roadCasing, major ? p.majorFill : p.roadFill);
  }
  for (let j = j0; j <= j1; j++) {
    const major = ((j % 4) + 4) % 4 === 0;
    line(x0, j * PITCH, x1, j * PITCH, major ? 32 : ROAD_W, major ? p.majorCasing : p.roadCasing, major ? p.majorFill : p.roadFill);
  }
}

const highwayY = (x: number) => 2560 + 0.42 * (x - 1240) + Math.sin(x / 1100) * 90;

function drawHighway(ctx: CanvasRenderingContext2D, x0: number, x1: number, p: MapPalette) {
  const path = () => {
    ctx.beginPath();
    for (let x = x0; x <= x1; x += 90) {
      const y = highwayY(x);
      if (x === x0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    }
  };

  path();
  ctx.strokeStyle = p.highwayCasing;
  ctx.lineWidth = 46;
  ctx.stroke();

  path();
  ctx.strokeStyle = p.highwayFill;
  ctx.lineWidth = 40;
  ctx.stroke();

  path();
  ctx.strokeStyle = p.highwayTraffic;
  ctx.lineWidth = 6;
  ctx.setLineDash([95, 330]);
  ctx.stroke();

  path();
  ctx.strokeStyle = p.highwayFill;
  ctx.lineWidth = 2.5;
  ctx.setLineDash([14, 16]);
  ctx.stroke();
  ctx.setLineDash([]);
}

/*
  Canvas text cannot inherit a CSS variable, so the map asks for the interface font itself. The
  inline --ui-font is cheap to read every frame and is exactly what changes when a face is loaded;
  the computed stack behind it is only resolved when that changes.
*/
let seenInline = '';
let resolvedStack = '';

function labelFont(): string {
  const inline = document.documentElement.style.getPropertyValue('--ui-font');
  if (inline !== seenInline || !resolvedStack) {
    seenInline = inline;
    resolvedStack =
      getComputedStyle(document.documentElement).getPropertyValue('--font').trim() ||
      'system-ui, sans-serif';
  }
  return resolvedStack;
}

function drawLabels(ctx: CanvasRenderingContext2D, cam: Camera, ox: number, oy: number, w: number, h: number, p: MapPalette) {
  const zoom = Math.max(cam.zoom, 0.45);
  const size = Math.min(13, 11 * zoom);
  ctx.font = `500 ${size}px ${labelFont()}`;
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.lineJoin = 'round';

  // labels run along their own street: world-vertical streets read bottom-up
  const label = (wx: number, wy: number, text: string, vertical: boolean) => {
    const pt = project(cam, ox, oy, wx, wy);
    if (pt.x < -80 || pt.x > w + 80 || pt.y < -40 || pt.y > h + 40) return;

    let angle = (-cam.heading * Math.PI) / 180 + WORLD_SKEW + (vertical ? Math.PI / 2 : 0);
    if (Math.cos(angle) < 0) angle += Math.PI;

    ctx.save();
    ctx.translate(pt.x, pt.y);
    ctx.rotate(angle);
    ctx.strokeStyle = p.labelHalo;
    ctx.lineWidth = 3;
    ctx.strokeText(text, 0, 0);
    ctx.fillStyle = p.label;
    ctx.fillText(text, 0, 0);
    ctx.restore();
  };

  const ix = Math.round(cam.x / (PITCH * 4));
  const iy = Math.round(cam.y / (PITCH * 4));
  for (let k = -1; k <= 1; k++) {
    const sx = ix + k;
    const sy = iy + k;
    label(sx * PITCH * 4, cam.y, STREETS[((sx % STREETS.length) + STREETS.length) % STREETS.length], true);
    label(cam.x, sy * PITCH * 4, STREETS[((sy + 3) % STREETS.length + STREETS.length) % STREETS.length], false);
  }
}

function drawReticle(ctx: CanvasRenderingContext2D, cx: number, cy: number, w: number, h: number, p: MapPalette) {
  const r = Math.max(15, Math.min(w, h) * 0.028);

  const halo = ctx.createRadialGradient(cx, cy, r * 0.4, cx, cy, r * 2.6);
  halo.addColorStop(0, 'rgba(0, 0, 0, 0.18)');
  halo.addColorStop(1, 'rgba(0, 0, 0, 0)');
  ctx.fillStyle = halo;
  ctx.beginPath();
  ctx.arc(cx, cy, r * 2.6, 0, Math.PI * 2);
  ctx.fill();

  ctx.strokeStyle = p.reticle;
  ctx.lineCap = 'round';

  ctx.lineWidth = 2.5;
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.stroke();

  ctx.lineWidth = 1.5;
  ctx.globalAlpha = 0.75;
  for (const [dx, dy] of [
    [1, 0],
    [-1, 0],
    [0, 1],
    [0, -1],
  ]) {
    ctx.beginPath();
    ctx.moveTo(cx + dx * (r + 5), cy + dy * (r + 5));
    ctx.lineTo(cx + dx * (r + 26), cy + dy * (r + 26));
    ctx.stroke();
  }
  ctx.globalAlpha = 1;

  ctx.fillStyle = p.reticle;
  ctx.beginPath();
  ctx.arc(cx, cy, 2.5, 0, Math.PI * 2);
  ctx.fill();
}

export function renderMap(
  ctx: CanvasRenderingContext2D,
  opts: {
    cam: Camera;
    width: number;
    height: number;
    dpr: number;
    palette: MapPalette;
    focus?: Focus | null;
    pitch?: number;
  },
) {
  const { cam, width: w, height: h, dpr, palette: p } = opts;

  // the car is drawn at the focus centre, so the navi window gets it, not the screen
  const ox = opts.focus ? opts.focus.x + opts.focus.w / 2 : w / 2;
  const oy = opts.focus ? opts.focus.y + opts.focus.h / 2 : h / 2;

  // 3D is the plane tilted away from the camera: an orthographic squash, not a perspective
  const squash = Math.max(0.35, Math.cos(((opts.pitch ?? 0) * Math.PI) / 180));

  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  ctx.fillStyle = p.land;
  ctx.fillRect(0, 0, w, h);

  const radius = Math.hypot(w, h) / 2 / (cam.zoom * squash) + PITCH;

  ctx.save();
  ctx.translate(ox, oy);
  ctx.scale(1, squash);
  ctx.rotate((-cam.heading * Math.PI) / 180 + WORLD_SKEW);
  ctx.scale(cam.zoom, cam.zoom);
  ctx.translate(-cam.x, -cam.y);

  const x0 = cam.x - radius;
  const x1 = cam.x + radius;
  const y0 = cam.y - radius;
  const y1 = cam.y + radius;

  drawBlocks(ctx, x0, y0, x1, y1, p);
  drawRiver(ctx, x0, x1, p);
  drawRoads(ctx, x0, y0, x1, y1, p);
  drawHighway(ctx, x0, x1, p);
  ctx.restore();

  if (cam.zoom > 0.55) drawLabels(ctx, cam, ox, oy, w, h, p);
  drawReticle(ctx, ox, oy, w, h, p);
}
