# Launcher mockup (Toyota-style)

A web mockup of the launcher UI for an Android head unit, modelled on OEM Toyota
multimedia systems (Entune / Touch 2 era) and modernised for a higher-resolution
display. The Android implementation will be a native rewrite, so this project is
also the executable spec for that work.

## Run

```bash
npm install
npm run dev        # http://localhost:12000
npm run build      # static build in dist/
npm run typecheck
```

## Views

| View | How to reach it |
| --- | --- |
| Home / widgets (default) | `?layout=clock-eco` (default), `?layout=navi`, `?layout=phone` |
| Fullscreen map | `?view=map`, or tap the navi tile, or press `m` |

Dev overlays: `?dev=1` shows the control bar (hidden by default with `?dev=0`).
Keys: `d` toggles it, `m` switches view, `Esc` returns home.

| Param | Values |
| --- | --- |
| `layout` | `clock-eco` \| `navi` \| `phone` |
| `view` | `home` \| `map` |
| `mode` | `day` \| `night` (map style only; the UI theme is dark) |
| `screen` | `fill` (default) \| `1024x600` \| `1280x480` \| any `WxH` |
| `dev` | `1` \| `0` |

## Fitting the screen

Two modes, chosen with `?screen=` or the dev bar:

- **fill** (default) — the launcher fills whatever window it is given. This is what
  runs on the head unit, where the window *is* the screen.
- **device** — `?screen=1280x480` lays the launcher out at exactly that many CSS
  pixels and scales it to fit the window, letterboxed, so you see the true
  proportions of a specific head unit on any monitor. The design unit becomes
  `--u = height / 100 px`, and the map canvas is rendered at a matching backing
  resolution so it stays crisp when scaled up.

Presets in the dev bar: 1024x600, 1280x720, 1920x720, 2400x1080. Anything else via
the URL, e.g. `?screen=1280x480`.

## Structure

```
src/
  styles/tokens.css      all design tokens; --u is 1% of viewport height
  styles/global.css      reset, stage, transitions
  components/
    TopBar.tsx           persistent bar: title, time, status cluster
    WidgetCard.tsx       the tile surface (gradient, halftone band, border)
    WidgetGrid.tsx       2x2 grid, per-cell borders, per-cell map shade
    MapRail.tsx          compass / 3D / zoom rail, shared by navi tile and map
    icons.tsx            hand-drawn SVG icons, no icon dependency
  widgets/
    registry.ts          widget id -> component, plus `bare` flag
    layouts.ts           which widget sits in which grid area
    Clock/Phone/Eco/Audio/Weather/Navi widgets
  map/
    MapController.ts     owns the single camera, follow sim, drag, zoom
    renderMap.ts         procedural vector map renderer (canvas 2D)
    palettes.ts          day/night map colours
    MapSurface.tsx       the one canvas
  views/
    HomeView.tsx         widgets subview
    MapView.tsx          fullscreen subview (no top bar)
  dev/DevBar.tsx         mockup controls
```

## Two rules the layout depends on

**Scaling.** Nothing is positioned in pixels. `--u: 1vh`, and every size is a
multiple of it, so the launcher keeps its proportions at 1024x600, on a 21:9
phone, or on anything else. Type is clamped so desktop previews stay sane.

**One map.** `MapController` holds one camera and `MapSurface` renders one
canvas behind everything. The navi tile is a bare grid cell: it has no card
background and no shade, so it is literally a window onto that same map. It is
not a second map instance.

## Widget model

A layout is a list of `{ id, area, side }` slots. `area` is a CSS grid area, so a
widget spans a quarter (`half-v` is just `area: '1 / 1 / 3 / 2'`). Adding a
widget means adding a component and one registry entry — the grid does not care
what is in it.

## Not done yet

- Menu page (next up), and the remaining launcher pages.
- Widget customisation / long-press edit.
- Real map data: `renderMap` is procedural on purpose — no API keys, no network,
  works offline. Swap the renderer behind `MapSurface` when real tiles arrive.
- Hardware integration: DCM/signal/wifi/battery are static mockups.
