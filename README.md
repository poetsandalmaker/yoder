# Yoder

A launcher for an Android head unit, built to look and behave like the OEM Toyota
multimedia system. The unit it runs on is an ATOTO A5L: 1024x600, 32-bit MT8163, Android 9.

The mockup comes first. It is a web build of the launcher, and because the Android app is a
native rewrite, the mockup is also the executable spec for that work.

| Path | What |
| --- | --- |
| `src/`, `design/`, `package.json` | the mockup, at the root for now |
| `android/` | the app — not yet |
| `AGENTS.md` | constraints, measurements, and the decisions behind them |

Releases are published here as GitHub Releases, one universal APK each, named
`alpha-YYYY.MM.DD.HHMM` in Mountain Time. The launcher's updater will read them.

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
| Menu | `?view=menu`, or press `n` |
| Setup | `?view=setup`, the Setup tile on the Menu, or press `s` |
| Software Update | Setup → General → Software Update, or `?view=setup&update=found` |

The controls live in a rail *below* the screen, never over it. `?dev=0` hides the
rail entirely. Keys: `d` toggles the rail, `n` opens the menu, `s` opens Setup,
`m` switches view, `h` / `Esc` go home.

| Param | Values |
| --- | --- |
| `layout` | `clock-eco` \| `navi` \| `phone` |
| `view` | `home` \| `menu` \| `setup` \| `map` |
| `mode` | `day` \| `night` (map style only; the UI theme is dark) |
| `theme` | `blue` (default) \| `amber` \| `red` \| `green` |
| `screen` | `fill` (default) \| `1024x600` \| `1280x480` \| any `WxH` |
| `dev` | `1` \| `0` |
| `update` | with `view=setup`: `found` \| `detail` \| `terms` \| `dialog` \| `downloading` |

## Menu

Six tiles in a four-across block over the map, shaded far harder than the Home
gutters are so the tiles carry the page. Tiles reuse the widget card look
(`.card--flow`) rather than redefining it, so the gradient, halftone band and
hairline border stay in one place. Geometry comes off the reference: 810px of
grid at 1024x600, 195x195 square tiles, 21px gaps, block centred, `Display` pill
bottom right, capsule-shaped, sitting close to the bottom edge.

The block is sized to the vertical budget: bar (14u) + top gap + two square rows
+ gap + pill + bottom has to come to 100u. A 140.5u block gives 32.5u tiles,
which is as large as that budget allows. Four across is the identity of the screen, so it holds
at every aspect: on a screen narrower than the design aspect the block scales
down rather than re-flowing.

The launcher is designed for landscape. The unit is 1% of height, which is right
for the fluid widget grid but too big for width on a portrait phone, so the
fixed-proportion pieces — the bar and the menu block — cap their unit against
screen width (`--bh`, `--mu`, both `cqw` against the stage). Every landscape
screen at or wider than 1024x600 is unaffected and takes the token values.

Tile actions are stubs — Destination opens the map, the rest are inert. The
reference also shows a Radio / SXM row cut off at the bottom edge; that is the
next screen's business and is not built yet.

## Setup

Two columns that share one row height — the category list draws the selected
category's settings in the panel on the right, and the panel gets a scroll
column of its own on its right edge. Rows are 13.4u, which is what lets the list
and the panel read as a single grid.

The two halves scroll differently on purpose:

- **List**: paged, and it slides. Each page is its own layer: the next one is
  mounted sliding in while the old one slides out, so a press or a flick reads
  as movement, not a swap. A flick or a chevron press moves a whole screenful. The
  chevrons take a row slot exactly like an item, so the column never shows a
  half row, and they only exist while there is somewhere to go — a down chevron
  at the bottom when more categories follow, an up one at the top once you have
  paged. The last page keeps a full column by paging to `total - slots + 1`.
- **Panel**: ordinary finger scrolling, partial rows and all. The scroll column
  shows a real thumb and two chips; the chips page by one viewport and dim at
  the ends.

A row's furniture says what it does.

A chevron means a picker. Its choices unroll underneath it, pushing the rows
below, radios on the left and each choice taking an ordinary row slot so the
panel keeps its rhythm. The open row is filled and its chevron turns up. Picking
one collapses the choices again.

The panel itself fades from its theme's surface colour at the top to near black at the
bottom, and the rows' rules start short of the panel's left edge. There are no vertical
rules: the category list differs from the panel by its surface, and the scroll column has no
surface of its own.

A switch toggles in place.

Except on Permissions, where the switch only mirrors what Android says. Yoder
cannot grant itself the home role, location or install permission, so tapping
one of those rows hands off to whichever system screen owns the grant — a radio
list for the home app, a runtime dialog for location, a settings page for
installing. The mockup draws those screens plainly and labels them, because they
are not our design; they exist so the hand-off is legible. The switch follows
what comes back.

A row with neither opens a full page of its own, sliding in from the right over
the split view. The top bar takes that page's title and a return chip — a
rectangle the width of the scroll column — takes the column's top slot. The
Clock page also carries a live readout in the bottom right that follows its
24-hour switch.

Theme Setting is live: the four themes retint the whole launcher, not just this
screen — including the title in the top bar — the settings surfaces, the accent that fills selections, switches and
the scroll thumb, and the Home and Menu cards' gradient, glow and halftone. The
picker shows each theme's own colours with its name beside them, and the choice
survives in the URL as `?theme=`. Red is matched to the OEM red screenshot
(crimson title, maroon category column, crimson fills and thumb); amber and
green follow the same relationship.

Only the first category is reference-matched: Clock, Language, Theme Setting,
Beep and Units of Measurement come straight off the screenshot. The rest are
plausible stand-ins, along with the sub-page contents. Permissions is ours, not
the OEM's.

## Software Update

Setup → General → Software Update is the OEM update screen, off the seven screenshots in the
reference folder. It is one page with two states, not two pages: *Check for Update* becomes
*Update Software* once a check finds something and the `New` column goes from a dash to the build
number. The result is reported by a modal — the same dialog as the confirm below, with the buttons
left off — which dims the pane and fades by itself after a moment. Model Info and History render
and do nothing — they are furniture until the owner asks for the screens behind them.

From there: *Update Software* → **Software Update Detail** (release notes, OK) → **Terms of
Service** (the same notes, Agree/Disagree) → a confirm dialog naming the size, Yes/No → the
install screen. Disagree and the return chip leave the flow; No closes the dialog.

The install screen is a page under the bar rather than a veil over the screen, because the
reference shows none of the update page behind it and the bar still reads *Software Update*. It
has no return chip, no scroll column and nothing to press: on the unit that is the moment the
APK goes to the package installer and the screen goes away with the reboot.

The three panes are plain components in `views/SoftwareUpdate.tsx`, mounted by a `view` on the
page, so the bar title, the slide and the return chip are still the split view's. The dialog is
`components/Dialog.tsx` and knows nothing about updates.

Both the check and the install are faked: the check always finds build 1225, and the size in the
dialog is a constant.

## The bench

The mockup is a workbench, not a full-bleed page. The head unit — a bezel with a
hard Home key in the chin — is centred on a dark backdrop, and the dev controls sit
in a rail underneath it. Nothing overlaps the screen.

- **Home key**: the round key bottom-left of the bezel. It is the mock hardware
  home button. From any other view it returns to Home; pressed while already on
  Home it opens the Menu, and a further press comes back. (`h` / `Esc` stay a
  plain way out of anywhere — Escape should never land you in a menu.)
- **Rail**: view, widget layout, map style, reload, target screen. `d` hides it,
  which also lets the head unit grow to fill the bench.

Two screen modes, chosen in the rail or with `?screen=`:

- **device** (default) — `1024x600`, the head unit. The launcher is laid out at
  exactly that many CSS pixels and the whole unit is scaled to fit the window, so
  proportions are true on any monitor. `--u = height / 100 px`, and the map canvas
  renders at a matching backing resolution so it stays crisp when scaled up.
- **fill** — no bezel, the launcher fills the bench. This is how it runs on the
  device itself, where the window *is* the screen.

Presets: 1024x600 (head unit), 1280x720, 1920x720, 2400x1080, fill. Anything else
via the URL, e.g. `?screen=1280x480`.

## Phones and small screens

The bench is usable on a phone. The rail wraps onto as many rows as it needs and
scrolls if it must, so no control is ever off the edge. The bezel furniture (side
padding, chin, Home key) is sized in screen pixels rather than design pixels, so
the Home key stays a 38px tap target even when a 1024x600 panel is squeezed into a
390px-wide portrait window — only the screen inside the bezel scales.

A landscape panel shown in a portrait window is unavoidably small; for real device
testing use landscape, or `?screen=fill` to drop the bezel entirely and let the
launcher fill the screen.

Pull down on the page to reload it, or use **reload** in the rail. Pull-to-refresh
works everywhere except over the map, which reserves drags for panning.

## Structure

```
src/
  styles/tokens.css      all design tokens; --u is 1% of the screen height
  bench/                 workbench: device frame (bezel + Home key), bench css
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
    MapController.ts     the camera, follow sim, compass states, zoom
    renderMap.ts         the dummy map: procedural streets on canvas 2D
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

**One map.** `MapSurface` mounts one canvas behind everything, and
`MapController` drives its camera. The navi tile is a bare grid cell: it has no
card background and no shade, so it is literally a window onto that same map —
it tells the controller its rectangle and the car is drawn at that rectangle's
centre. It is not a second map instance.

The map is a **dummy**: `renderMap.ts` draws procedural streets, not real tiles.
No map library, no network, no WebGL. The real map is the Android app's job.

## Widget model

A layout is a list of `{ id, area, side }` slots. `area` is a CSS grid area, so a
widget spans a quarter (`half-v` is just `area: '1 / 1 / 3 / 2'`). Adding a
widget means adding a component and one registry entry — the grid does not care
what is in it.

The area splits into two equal halves, each carrying the same margin
(`--page-margin`) on all four sides. That gives three spacings: one margin at the
screen edges, one margin between tiles stacked in a half, and two where the halves
meet, so the centre gap is the widest. A hairline runs down the exact middle of
the unit, bisecting that centre gap.

Nothing is rounded — `--radius` is 0, the glass has no corner radius, and tiles
and bar chips are square. The one exception is the Menu's `Display` button, which
is a capsule (`border-radius: 999px`) because the reference draws it as one.

Gaps are not a colour: they are one translucent dark shade with a backdrop blur,
so the map shows through them, softened. That is a single layer behind the tiles,
cut around any tile that bleeds through it.

A widget flagged `bare` in the registry (currently the navi tile) has no margin
and no shade. It fills its half exactly — top bar to screen edges, and its inner
edge on the centre line — and its control rail sits flush against that left edge,
so the rail lands on the screen edge when the tile is in the left half and on the
centre line when it is in the right half.

## The app updates itself

The Android app (not the mockup) checks this repository's releases, downloads the APK and hands
it to the system installer. The mockup's Software Update page is the design for it; AGENTS.md
records the mechanics — the tag-derived `versionCode`, the download path, and why the installer
is a system screen we never draw.

## Not done yet

- Remaining launcher pages: Audio, Apps and the rest.
- Widget customisation / long-press edit.
- The real map: the mockup's is a dummy on purpose. The app gets MapLibre with
  offline tiles; the mockup keeps the behaviour (one instance, navi window,
  compass states) that the app will implement.
- Hardware integration: DCM/signal/wifi/battery are static mockups.
