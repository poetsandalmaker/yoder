# Project: Toyota-style launcher for an Android head unit

## Working agreement

**Read the first 30 lines of AGENTS.md before every command.** That is rule one, and it is first
because it is what keeps the other seven alive: they were written after sessions that produced
nothing while the owner watched, and they decayed because nothing put them in front of me at the
moment they applied. Chain the read at the front of the command, not in a call of its own.

1. **Hold.** When the owner says "hold", or says anything is taking too long: five lines of
   state, no tool calls, until directed. Do not infer "work faster" from impatience — that
   inference is what turned two requests to stop into two more test runs.
2. **Two strikes.** A second failure of the same approach means the approach is wrong: say so
   out loud, then switch. No third attempt.
3. **Declare before shipping.** Before a build: what verifies it, and whether that has run.
   Before "I can't find it": what was searched.
4. **Direct edits only.** Write the file; never script a transformation of it.
5. **Read before writing.** Read the whole method, and copy the exact text before replacing it.
6. **Measure, don't infer.** A failing test or a render diff beats a theory shipped to the unit.
7. **Small steps.** One seam per PR; over ~150 lines, split it or ask first.

Budgets count actions, not calls, or the read eats the budget.

Web-based mockup first, Android launcher later. Target display 1024x600, but layout must be
resolution independent (testing later on a phone with a much wider aspect ratio).

## Repository and releases

The repo is `poetsandalmaker/yoder`, default branch `main`. Work lands by PR — nothing is
pushed straight to `main`.

The mockup sits at the repo root for now (`src/`, `design/`, `package.json`); the Android
project will be `android/`. If that ordering gets awkward once the app exists, the mockup can
move to `mockup/` in one commit.

**Releases are how the unit gets the app.** No adb, so GitHub Releases on this repo are the
distribution and update channel: one universal APK per release, published as an asset.

- Version scheme: **`alpha-YYYY.MM.DD.HHMM`** in **America/Denver**, 24-hour, minute
  resolution. More than one alpha lands per day, so the date alone is not enough.
- `versionCode` is **minutes since 2026-01-01 00:00 America/Denver** — `2026-12-24 15:30` is
  `515010`. A timestamp cannot be the code itself: `versionCode` is a signed 32-bit int, tops
  out at 2,147,483,647, and `202612241530` is a hundred times that. Minutes fit until the year
  6080 and rise by one a minute, so they are monotonic with no bookkeeping.
- Two releases must be at least a minute apart or they collide in `versionCode`; the label's
  minute resolution is the natural floor anyway.
- Gradle derives both from `ZonedDateTime.now(ZoneId.of("America/Denver"))`, never from the
  machine clock, which is UTC here. The zone handles DST: the label can repeat during the
  fall-back hour, the code cannot.
- **The tag is the APK's own `versionName`**, read back out of the built file, never from
  `date -u` or the shell clock:
  `aapt2 dump badging app-release.apk | sed -n "s/.*versionName='\([^']*\)'.*/\1/p"`.
  A build at 17:42 on the 24th in Denver was once published as `alpha-2026.12.25.0043` while
  the APK inside said `alpha-2026.12.24.1742`.
- **The asset is `yoder-<versionName>.apk`**, copied from Gradle's `app-release.apk` before
  upload. GitHub cannot rename an asset, so a wrong name means delete and re-upload.
- The updater reads `releases/latest`, compares `versionCode`, downloads the APK and hands it
  to the package installer. `latest` ignores drafts and pre-releases, so those are safe to use
  while a build is being checked.
- Unauthenticated GitHub API allows 60 requests an hour per IP; a manual check is fine, a
  polling loop is not.
- **Signing: one key, committed to the repo on purpose** at `android/keystore/`, credentials
  and all. The user's priority is never having to manage it, and the repo is the only store
  that outlives this sandbox. See that directory's README for the reasoning and the cost.
  SHA-256 `1B:53:80:71:…:08:10:C3`, alias `yoder`, valid to 2126.
- **Never rotate that key.** Android refuses an update signed by a different certificate
  (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`); the remedy is uninstall and reinstall, losing the
  launcher's settings and nothing else. It does **not** wipe the unit — that is only true of
  apps in the system image, and ours is a normal user app.

### Cutting a release

1. Merge the PR to `main` first. Releases are cut from `main`, never from a feature branch.
2. `cd android && ./gradlew assembleRelease`, with `JAVA_HOME=~/jdk` and `ANDROID_HOME=~/android-sdk`.
   Use the wrapper — there is no `gradle` on `PATH`.
3. Read the tag back out of the APK (the command above), never off the clock.
4. `git tag -a "$TAG" -m "<what changed>" <main sha> && git push origin "$TAG"`.
5. `cp app/build/outputs/apk/release/app-release.apk /tmp/yoder-$TAG.apk`, then
   `gh release create "$TAG" /tmp/yoder-$TAG.apk --title "yoder $TAG" --notes ...`.
6. Check it: the asset is `yoder-<TAG>.apk` and the release's `tagName` equals the APK's
   `versionName`. If they differ, delete the release and tag and redo it.

## Reference materials (IMPORTANT)

The user's Google Drive folder for reference material (screenshots, videos, mockups):

  https://drive.google.com/drive/folders/1w-Qp7pGfm4LgV_ZjDqLWQGV7vlHk83Qe

Any time the user says "the Google drive folder", "my drive folder", "reference folder", etc.,
this is the folder. It is shared publicly and can be pulled without auth:

    python3 -m gdown --folder "https://drive.google.com/drive/folders/1w-Qp7pGfm4LgV_ZjDqLWQGV7vlHk83Qe" -O /tmp/drive

Screenshots are captures of YouTube videos of OEM Toyota (Entune / Touch 2 era) multimedia
systems, so they are soft, slightly keystoned, and include the display bezel.

Locally vendored copies live in `design/reference/` (uncommitted working copies):

| file | content |
| --- | --- |
| 01-menu-tile-grid.png | "Menu" page: 6 nav tiles over dimmed map, Display button, Radio/SXM strip |
| 02-home-widgets-clock-scout-eco.png | Home: clock (full-left) + Scout GPS Link + Eco MPG/Range |
| 03-home-widgets-phone-audio.png | Home: Scout/phone (full-left) + Register Phone + Audio Off |
| 04-home-widgets-navi-half.png | Home: Alexa + weather (left quarters) + Navi widget (full-right) |
| 05-map-fullscreen-address.png | Fullscreen map: no top bar, floating clock chip, address panel, zoom/compass rail |
| audio-app/ | six captures of the Audio app: Source grid with Audio Off, Radio + Presets on FM (both preset pages), SXM now playing with artwork, and Setup > Audio |

## UI structure being reproduced

Home = moving map + two subviews:
1. **Widgets** - opaque top bar (time + page title "Home"), grid of widgets over a shaded map.
2. **Fullscreen map** - top bar hides; time survives as a small floating chip.

Top bar is a persistent element across the launcher, except fullscreen map.

Widget grid: 2x2 even quarters; a widget may span a full vertical half. Known widgets:
clock, phone, eco, audio, weather. The **Navi widget is special**: instead of an opaques card it
lets the map show through and adds map controls (compass, zoom +/-) as a vertical rail on its
inner edge.

## Measured design tokens (from 02/04/05, normalised)

- Top bar: solid #0B0B0D, ~16% of screen height (~96px at 600h). Title left, large bold time
  right, status cluster far right (DCM/DCM badges, signal bars, wifi, battery).
- Widget card: vertical gradient #0E1214 -> #262A51, halftone dot band across the bottom ~18%,
  ~1-2px light border #C9CCE0, near-square corners (~4px radius), light bottom inner edge.
- Gutter/frame between cards: light lavender-grey ~#9A98AC, ~6-8px, forms one framed panel.
- Text: #F3F2FF-ish white; periwinkle accent for buttons ~#7C8CC8; gold ~#D9C87A for the
  Scout GPS Link mark.
- Map appears in both light (day) and very dark (night) styling; assume day/night theming.
- Typography is *not* Toyota Type (user has confirmed); exact face unidentified. Inter is the
  working substitute.

## Stack and conventions (agreed)

- Vite + React + TypeScript, no UI library, plain CSS files imported per component.
- Android will be a **native rewrite**, so this codebase is the executable spec: keep each
  widget self-contained, keep layout declarative, avoid clever abstractions.
- Layout is resolution independent by construction: `--u: 1vh` in `tokens.css` and every size
  is a multiple of it. Never hardcode px for layout.
- Font: Inter for now (user has their own font, unidentified OEM face). Swap via `--font`.
- Dark theme only; the top bar is pure black in every theme.
- Theming: four hues (`blue` default, `amber`, `red`, `green`) and they live in
  `styles/themes.css` as `[data-theme='…']` token blocks, keyed off the attribute
  App puts on `.stage`. Never write a hue into a component stylesheet — it goes in
  as a token or the theme will half-apply. The themed tokens are `--title-ink`
  (the bar title is tinted — see the OEM red screenshot), `--accent`,
  `--accent-ink`, `--accent-lit` (switch fills, scroll thumb), `--accent-deep`
  (the open picker row, gradient bottoms), `--accent-chip`, the settings
  surfaces (`--panel-bg`, `--col-bg`, `--list-bg`, `--list-sel`,
  `--list-sel-ink`, `--rule`), and the card (`--card-mid`, `--card-bottom`,
  `--card-glow`, `--card-inner`, `--dot`). `--gold` and the inks are
  deliberately fixed: house colours, and white on dark reads the same in all
  four themes.
- The expanded picker list sits on its own light plane (`--opts-bg` /
  `--opts-ink` / `--opts-rule` / `--opts-radio`), as it does in the OEM: the
  choices lift off the panel in every theme, so those four are on `:root`, not
  per-theme. The open row above it is a solid `--accent-deep` fill with white
  ink, also per the reference.
- Modernised, not pixel-faithful: same language and proportions, crisper type, finer halftone.

## Run

    npm install
    npm run dev      # port 12000 (dev), 12001 (preview)
    npm run build
    npm run typecheck

URL params for reviewing states: `?layout=clock-eco|navi|phone`, `?view=home|map|menu|audio|setup`,
`?mode=day|night`, `?screen=fill|WxH`, `?dev=0|1`. Keys: `d` dev bar, `m` map, `n` menu,
`a` audio, `s` setup, `h`/`Esc` home.

## Bench and screen fitting

- The app is a workbench (`src/bench/`): head unit bezel + hard Home key centred on a
  backdrop, dev controls in a rail underneath. Nothing overlaps the screen — keep it
  that way, the user asked for controls to live off-screen.
- Default is device mode at the user's real head unit: **1024x600** (`HEAD_UNIT` in
  `dev/screen.ts`). The stage is laid out at exactly WxH CSS px and the whole bezel is
  `scale()`d to fit the bench, measured with a ResizeObserver on `.bench__screen`.
- `?screen=fill` drops the bezel and fills the bench (how it runs on the device).
- `--u` is always derived from the screen height (device: target h, fill: measured
  bench height), never from `vh`.
- Bezel furniture (pad, chin, Home key) is sized in **screen** px so it stays
  tappable when the unit is small; only the stage inside the glass is scaled.
  Do not move those back into design units.
- The rail wraps and scrolls (`touch-action: pan-y`, because body is `none`), and
  the dev bar wraps per group, so narrow screens never hide a control.
- Map drag deltas are divided by the stage scale before being converted to world units, because
  the bench `scale()`s the stage to fit and the pointer works in screen pixels.
- Widget page spacing is one number: `--page-margin`, carried by each half on all
  sides. Screen edges get 1x, tiles stacked within a half get 1x, and the two
  halves meet for 2x, so the centre gap is widest. At 1024x600: 12 / 12 / 24.
  Do not make the row gap 2x — it looks wrong against the reference.
- No rounded corners on UI: `--radius: 0`, square chips/pills, square glass.
- Type is a seven-step ladder in `--u` (micro 2.4 / caption 2.8 / body 3.9 /
  head 5 / display 6.9 / time 10 / clock 14.4). Never set a raw font size in a
  component and never scale a step with `em` or a multiplier — that is how 18 and
  19px appeared side by side. Glyphs: `--glyph-sm/md/lg/xl` = 3.6/5/6.2/7.4u.
- Reference calibration: card titles read ~0.8x the bar title (they were 0.57x
  before the ladder), the clock is ~14u, the map rail is ~8% of width in the navi
  tile and ~6.5% fullscreen, rail buttons ~6.2u. Rail is 12u everywhere.
- `--bar-h` is 14u, not 16u: the reference bar is ~13.8u. A 16u bar makes the
  clock look oversized next to the tiles.
- Home key (`pressHome` in `App.tsx`, the bezel button): Home → Menu, everything
  else → Home. Keyboard `h`/`Esc` only ever goes Home. Don't collapse the two —
  the asymmetry is deliberate.
- Setup: `src/views/SetupView.tsx` + `SetupView.css` (`?view=setup`, key `s`,
  reached from the Menu's Setup tile). Row height is one shared token
  (`--row-h` 13.4u) for both columns — do not let the list and panel drift.
  List width `min(55u, 42%)`, scroll column 11u, panel takes the rest. The list
  is **paged, not scrolled**: items render from an `offset` and the chevrons are
  rendered *in place of* an item row (same height), only when `offset > 0` /
  more content follows. Each page is a `.setup__page` layer; paging keeps the
  old layer mounted as `--out` and slides both by their own height (260ms), then
  drops the old one on a 320ms timer. Do not go back to slicing a single list —
  that swaps pages instantly and the column flashes. The last page pages to `total - slots + 1` so no blank
  slots appear. The panel is a native scroll container (hidden scrollbar) with a
  custom column beside it; its chips page by `clientHeight`. Labels are
  `--fs-head` — measured, do not bump to display, long rows ellipsize.
  Row behaviour is read off the row's own furniture, keep it that way: a chevron
  = picker (choices open in place as `.setup-opt` rows on the same `--row-h`,
  radios left, the picker row gets `.is-open` and a flipped chevron, opening
  scrolls the last option into view); a switch = toggles in place; neither = a
  full page (`pages` map, `pageId` state) that hides the list, takes the bar
  title via `onTitle` and puts a return chip in the scroll column's top slot.
  Sub-pages hide the scroll column's track when they do not overflow. Selecting
  a choice closes the picker. Settings state is per panel, not global — the
  Clock page and General do not share their Time Zone.
  The two halves are stacked layers, not alternatives: `.setup__split` holds the
  list and panel, `.setup__sub` slides over it from the right (260ms) and slides
  back out on the way home, which is why both are mounted and why each scroll
  container needs its own `useScroller` ref. The outgoing layer is dropped on a
  timer, never on `animationend` (reduced motion never fires it). Choices unroll
  by animating `.setup-opts` height from 0 to `--opts-h`; the last choice is
  pulled into view on a timer after that, not during, because the height is not
  final until the unroll ends. The back chip is a rectangle the full width of
  the scroll column (`--radius` stays 0); the page up/down chips stay circles.
- Menu: `src/views/MenuView.tsx` + `MenuView.css`, `?view=menu`, key `n`, DevBar
  button. Six tiles, **4 across at every aspect** (never re-flow to 2 — that was
  tried and rejected), **square tiles** (`aspect-ratio: 1`), 140.5u-wide centred
  block (32.5u tiles), 3.5u gaps, 11.5u line icons, head-step labels. Tile size
  is bounded by the vertical budget (bar 14u + gap + 2 rows + gap + pill +
  bottom = 100u); 140.5u is the largest block that fits. Do not go back to
  188:177 — squares were asked for explicitly. The `Display` pill is a capsule
  (`border-radius: 999px`) — the deliberate exception to the square-everything
  rule — and is pinned to the bottom with `margin-top: auto`.
- Landscape is the target; portrait only has to be sane. `--u` is 1% of height,
  which suits the fluid widget grid but not the fixed-proportion bar and menu
  block, so those cap by width: `.topbar/.widget-grid/.menu-view/.split { --bh }` and
  `.menu-view { --mu: min(--u, .586cqw) }`, with `.stage` as the `cqw` container.
  At 1024x600 and every wider aspect the caps equal the token, so landscape is
  untouched. Do NOT put `container-type` on the tiles: it re-resolves `--mu`'s
  `cqw` against the tile and collapses the icons.
- Menu tile children must scale with `--mu`, not `--u` (icons 11u capped at 44%,
  labels `min(--fs-head, 5*--mu)`), or they overflow narrow tiles. Tiles are `.card.card--flow` so they inherit the panel
  look instead of redefining it — keep it that way. Scrim is `rgba(4,8,14,.72)`
  with a slight blur so streets still read through, matching the reference.
- Eco rows `flex: 1` so they fill the card, with a 4.4u top strip for the icon and
  a 2.4u bottom inset under the last rule. The value column is a fixed 55% so
  "26.1" and "374" line up — a plain flex row lets them drift.
- Gaps are a translucent dark shade + backdrop blur over the map, not an opaque
  frame colour. `.page-shade` is ONE layer behind the tiles with a hole measured
  around any `cell--bare` tile (see `WidgetGrid.tsx`); do not go back to per-tile
  scrims, they cannot dim the outer margin without dimming the navi window.
- `.page-divider` is the hairline bisecting the centre gap; it is hidden when a
  tile bleeds through the centre (`[data-bleed]`).
- Bare tiles (navi) carry no border and negative margins on all four sides, so the
  tile spans its half exactly: its left edge is the half boundary — the screen
  edge when the tile is on the left, the centre line when on the right.
- The navi's `MapRail` is always `side="left"` and therefore flush against that
  boundary. Do not flip it by the tile's side; it is the same edge in both cases.
- Touch: body is `touch-action: pan-y` so native pull-to-refresh works; only
  `.map-layer` is `none`. Never set `overscroll-behavior: none` globally.

**Gotcha:** `--u` must be overridden on `document.documentElement`, not on `.stage`.
`--bar-h`, `--gutter`, `--radius` and every `--fs-*` are declared in `:root` with
`var(--u)` inside them; a custom property's computed value is substituted where it is
declared, so overriding `--u` further down the tree does not recompute them.
See `README.md` for the file map.

## Software Update (mockup, 2026-12-25)

Built from seven new screenshots of the OEM update flow. It is the first screen whose content is
not rows, so the page model grew a hook rather than a special case:

- **A page can hand its body over.** `Panel` gained `view?: 'software' | 'softwareDetail' |
  'softwareTerms'`; when it is set, `SetupView` renders that pane instead of `renderRows`, and the
  bar title, the slide and the return chip keep working untouched. Anything new that is not rows
  should extend `view`, not branch inside the renderer.
- **A view pane owns the whole panel**, so it takes the panel's top padding too
  (`.setup__panel--view`). Without that, `min-height: 100%` inside a padded scroller is always
  over the height by the padding and the pane grows scroll furniture it does not need.
- **One page, two states.** *Check for Update* → the `New` column goes from `–` to the build number
  and the button becomes *Update Software*. The state lives on the view (`update` in `SetupView`),
  not in the page, because the flow walks across three pages and has to survive them.
- **The found notice is a modal, not a banner.** It is the same `Dialog` with the choices left off:
  dims the pane, holds 1.6s, fades 0.42s, then is dropped on a timer. The page underneath keeps
  the found state, so the notice reports a check, it is not the state. It cannot live in the pane
  component — only the view knows a check happened.
- **Model Info and History are furniture.** They render, they do nothing. The owner asked for
  that; do not invent screens behind them.
- **The flow:** Update Software → *Software Update Detail* (notes, OK) → *Terms of Service* (the
  same notes, Agree/Disagree) → confirm dialog (size, Yes/No) → the install screen. Disagree and
  the return chip leave the flow; No closes the dialog.
- **The confirm dialog is a component, not a page** (`components/Dialog.tsx`): dim, hairline box,
  two choices. It knows nothing about updates and covers its positioned parent, so it dims the
  pane and leaves the bar alone — which is what the reference does.
- **The install screen is a page under the bar, not a veil over the screen.** The reference shows
  nothing of the update page behind it, and the bar still reads *Software Update*, so it is opaque
  `--panel-bg` from `inset: var(--bh) 0 0 0` with no return chip and no scroll column. On the unit
  this is the moment the APK goes to the package installer, and the screen disappears with the
  reboot; nothing here is interactive.
- **Vertical budget.** The pane has to fit 86u (bar 14u) or it grows chevrons: ids 9u a line, table
  rows 10.8u, header 7u, buttons 9.6u. The `Current`/`New` columns are 24u/18u wide, which is what
  French needs — *Actuelle* and *Nouvelle* collide at 22u/15u.
- **The check is fake**: it always finds build 1225, and the dialog's size is a constant. The real
  one reads `releases/latest` and compares `versionCode` (see the release rules above).
- Strings live under `update` in the three dictionaries; the dialog's size is composed by a
  function. `?update=found|detail|terms|dialog|downloading` lands on a state for review.

## The mockup is the spec

`design/reference/` holds the reference images; `src/views/SetupView.tsx` is the runnable spec and
is edited before the Android code, not after. A row's furniture is the whole rule: a chevron is a
picker (its choices unroll under it), a switch is a toggle, and neither opens a page of its own.
Category chevrons mean nothing — the rail pages, it does not select — and a category change is
instant: there is no animation anywhere on that screen.

The owner's list is authoritative and both codebases carry it now: nine categories (General,
Bluetooth, Audio, Phone, Voice, Vehicle, Navigation, Wi-Fi, Apps) and their rows in the owner's
order and spelling. Display and Data are gone; the launcher's own display settings belong behind
the Menu's Display pill. Permissions is the last row of General. A page with no design yet is
empty on purpose: the app derives it from the nav row that opens it, so the page is titled with
its row's words and the two cannot drift, and the mockup lists the same pages by hand.

## Language and motion

Two settings every screen must read **when it draws**, never when it is built. Both live in
`src/settings.tsx`; the mockup keeps them in the URL so a reload holds them.

- **Language.** English is the source, in `src/i18n/en-US.ts`; `fr-CA.ts` and `es-MX.ts` are typed
  as `Dict`, so a missing key fails `npm run typecheck` instead of silently falling back.
  Languages are named by **locale, not language**: this ships Canadian French and Mexican Spanish
  because it is for North American head units, and a Paris driver does not read the same French as
  a Quebec driver (jumeler, forfait de données, L/100 km). A new region is a new file. Any French
  or Spanish device is served the variant we have rather than English.
  Units follow the locale too — L/100 km in Canada, km/L in Mexico, MPG in the US — and figures
  go through `formatNumber`, because fr-CA writes 9,0 where es-MX writes 9.0. Rows carry
  their words, so `SetupView` rebuilds its data when the dictionary changes. The starting value is
  the device language when we speak it and English when we do not — there is no "follow system"
  row, and picking a language overrides it. Never translate brands (Gracenote, DCM, Alexa, Scout,
  QWERTY); always show language names as endonyms so a user can always get back to their own.
  Composed strings are functions taking their values — no fragment assembly at the call site.
- **Motion.** `settings.motion` is one flag; `<html data-motion="off">` plus one rule in
  `global.css` stops every CSS transition and animation in the app, so a component that adds one
  later is covered without being told. JS timings read the flag directly. On Android the same
  switch should write `ANIMATOR_DURATION_SCALE` when we hold `WRITE_SECURE_SETTINGS` (adb or
  priv-app only — note this is *not* the same grant as brightness, which needs `WRITE_SETTINGS`),
  and otherwise drive our own pref while still reading the system value, so a system "off" always
  wins and the user can still turn ours back on.

The mockup does **not** narrow type to make a row fit — rows ellipsise and that is the accepted
state until the font question is settled. What rows must not do is waste width: a picker's value
sits next to its chevron (`margin-right: calc(var(--u) * 5)`), not in a column a fifth of the row
away from it, because that column came straight out of the title's space.

Translations are mine, not a native speaker's: treat `fr-CA.ts`/`es-MX.ts` as unreviewed. French
runs 15–25% longer than English and rows ellipsise today ("Unité de ..."). Toyota's answer, which
the owner wants eventually, is to narrow the type rather than truncate — that needs a font with a
width axis (variable `wdth`) or a condensed cut, and a fit ladder in the row renderer: try normal
width, then narrow, then ellipsis. Kerning alone will not buy the space; it is pair spacing, not
character width. Deferred until the font is chosen.

## The interface font

Bundled default is **Roboto Flex** (`@fontsource-variable/roboto-flex/full.css`), the one common
free family with a real width axis — `font-stretch: 25% 151%` — which is what Toyota's narrowing
behaviour needs. The UI font is the `--font` token, which reads `--ui-font` first, so a loaded face
takes over the whole app without any component knowing.

The driver can supply their own file: `src/font.ts` hands bytes to `FontFace`, adds it to
`document.fonts`, and sets `--ui-font`. Nothing in the app judges whether that file is licensed —
it comes from their device and choosing it is their call. That stance is also why the *bundled*
font must stay free: this repo is GPL-3.0 and publishes APKs, so anything committed here is
redistributed, and commercial font licences almost never permit that.

Today the picker is in the dev bar (`font` → pick a file, `reset` to go back), plus `?font=<url>`
to try a candidate straight off a URL. Where it belongs in the product UI is still open — it is not
in the owner's authoritative General list, so do not invent a row for it.

## Diagnostics without adb

The unit has no adb, so the launcher reports its own crashes. `Yoder` (the `Application`)
installs an uncaught handler that writes the trace to `filesDir/crash.txt`; the next start shows
it full screen in monospace, and Dismiss clears it. `MainActivity.onCreate` also wraps its own
body, so a crash on *this* start is drawn immediately instead of killing the process silently.

`./gradlew testDebugUnitTest` runs `LaunchTest`, which launches the activity and draws Home,
Menu and Setup at 1024x600 under Robolectric on **API 28 and 34**. It catches JVM-visible
failures (bad state, missing view, drawing exceptions) but not ART-level ones and not anything
the framework shadows — the `SecurityException` above passed it happily. Treat a green run as
"not obviously broken", never as "verified".

## Status

- Home widgets view and fullscreen map view are built and reviewed.
- Single map instance: one canvas behind everything; the navi tile is a bare grid cell that is a
  window onto it (no card background, no shade), and the car is drawn at that window's centre.
- The map is a **dummy**: a procedural canvas renderer (`renderMap.ts`, `palettes.ts`), day and
  night palettes, a simulated drive, drag and zoom. No map library, no tiles, no network, no WebGL.
- Compass: three states (2D north up, 2D heading up, 3D heading up), and recentre-first when the
  driver has panned away. 3D is a vertical squash of the plane — enough to read the state.
- Menu page: tiles on the tuned grid, page slides in from the right.
- Setup page: the split view (`ui/split/SplitView.kt`), driven entirely by `SplitSet` data
  (`ui/setup/SetupData.kt`) so Audio can reuse it. Rows come in five shapes: header, nav page,
  picker, toggle and grant.
- **The split is 30/70 of the width**, list then panel+column. It must not be a `u` measurement:
  `u` follows the height, so 55u was 32% of the width at 1024x600 and only 21% on the phone.
  The scroll column stays 17u because it is a touch target.
- Geometry from the mockup: row 12.6u, list top pad 3.5u, **panel top pad 3.5u** so row one sits
  level with category one, row padding 3.7u/2.7u, rule inset 2.4u, column 17u, chip 8.8u across
  (a circle, not the width of its column), back chip 10.8u. At 1024x600: 307 / 615 / 102.
- **Gestures are decided by movement, not by what the finger landed on.** Rows cover the panel,
  so a press always starts on a row: past the slop it becomes a drag and the tap is dropped.
  The panel scrolls like any scroller (OverScroller, with momentum); the category list is pages,
  so any drag moves exactly one page. Only the chevrons page the panel, and they land on the row
  grid so the two columns stay level.
- **The list's chevrons are furniture, not content.** They sit on fixed rows (the up chevron in
  the list's top pad slot, the down one right after the last row of the page), filled with the
  list background, and the page slides *behind* them inside a clip. Never draw a chevron as part
  of the sliding page: it then travels with the list and gets replaced mid-flight.
- **A page is the panel's width.** The rail stays where it is and keeps working behind the page,
  and the slide travels the page's own width, not the screen's. Full width is the exception and
  has to be asked for: `SplitPanel.full`, which nothing sets yet. `SplitLayout` hands out
  `panelPageLeft` and `fullPageLeft`; the mockup's `.setup__sub` carries the same offset, with
  `.setup__sub--full` for the exception.
- Opening a picker reveals it: once the choices finish unrolling, the panel scrolls so the whole
  block (row + choices) is in view, or so the row sits at the top when the block cannot fit. The
  rule is `Reveal.target`, a pure function with its own JVM tests — keep geometry decisions out
  of the view where they can be tested without a device.
- Permissions rows read the real system state (`RoleManager`, `checkSelfPermission`,
  `canRequestPackageInstalls`), cached in the activity and re-read in `onResume` and after a
  permission result. Pressing one hands off to the owning system screen; nothing here can grant.
- **`canRequestPackageInstalls()` throws `SecurityException` if the manifest does not declare
  `REQUEST_INSTALL_PACKAGES`** — not "returns false". That took the launcher down before its
  first frame, because the permission rows are read in `onCreate`. Both
  `REQUEST_INSTALL_PACKAGES` and `ACCESS_FINE_LOCATION` are now declared, and every grant read
  is wrapped: a ROM is allowed to refuse, and a refusal must not be fatal.
- `RoleManager` lives in `Roles.kt`, never in `MainActivity`: a class that mentions an API-29
  type can fail verification on the unit's API 28 even from inside a guarded branch.
- Software Update (mockup): one page with a found state, then Detail → Terms → confirm → install,
  all behind `Panel.view` so the bar and the slide keep working. Model Info and History are inert
  on purpose. The check and the install are faked.
- Software Update in the app: check against GitHub releases, download with progress, hand the
  APK to the system installer. The page is the first that is not rows (see the updater section).
- `SetupDataTest` pins the list's shape without a device: every nav row opens a page, a blank page
  carries its row's words, no page asks for full width, the categories are the owner's nine in
  order, and Permissions is last in General.
- Next: the Menu's Display pill takes the display settings that lost their category, then the
  Audio app on Android — its rail and panels are specified by the mockup now (see "The Audio
  app") — then the remaining empty pages as the owner designs them.

## The map

**The mockup's map is a dummy, deliberately.** `renderMap.ts` draws a procedural grid of blocks,
a river, streets, a highway and street labels onto a 2D canvas; `palettes.ts` gives it day and
night; `MapController` runs the simulated drive, drag, zoom and the compass. No map library, no
tiles, no network, no WebGL, no worker.

That is the point: real MapLibre was tried here and cost two sessions, so the mockup carries a
stand-in and the real map is the app's problem, not the spec's. What the mockup owes the app is
the *behaviour*, and all of it lives in `MapController`:

- **One map, one canvas.** The navi tile is a window: it tells the controller its rectangle
  (`focusOn`) and the renderer draws the car at that rectangle's centre, so the widget gets the
  car. A tap inside the rectangle opens the fullscreen view — that is the only hit test, and it is
  the window's tap region, not a probe.
- **The car is the reticle**, drawn by the renderer at the focus centre, so it cannot drift from
  the camera. 3D squashes the plane vertically by `cos(pitch)`; it is not a perspective.
- **Day and night are two palettes**, not two styles, and they are independent of the launcher's
  four themes: two palettes, not four themes times two.
- **The real map is deferred, and it is the app's**: MapLibre with offline PMTiles, per the
  Android target below. The app's `MapBackdrop.kt` is the equivalent of this dummy. Notes from the
  abandoned mockup attempt — the Bright style, the night transform, glyph and sprite vendoring,
  the four-tier PMTiles plan — are in
  `design/reference/orientation-transcript-2026-12-25.md` if that work is ever picked up.

## User clarifications (2026-12-24)

1. **Menu is the next page after Home** - it is essential for launcher navigation, so it follows
   Home, but Home gets nailed first. Reference `01-menu-tile-grid.png` is therefore a real
   upcoming screen, not just a styling reference.
2. **The "Radio / SXM" strip at the bottom of `01-menu-tile-grid.png` is NOT part of the UI.**
   It is silkscreen/text printed on the physical head unit bezel that was not cropped out.
   Never reproduce it in any mockup.
3. **Fullscreen map: ignore the address/coords panel and the "Enter" button** in
   `05-map-fullscreen-address.png`. They only appear in that capture and are NOT part of the
   default fullscreen map view. The floating time chip and the compass/zoom rail ARE in scope.

## Android target (first pass)

The device is an **ATOTO A5L running Android 9 (API 28)**, 1024x600 landscape.

**ADB is not available on this unit.** No USB debugging, no `adb connect`. Do not plan
around it, do not write instructions that assume it. Device facts come from two places
only: the firmware image below, and what the user observes on the unit.

**Firmware image** (the only technical source of truth for the unit):

  https://drive.google.com/file/d/1wmvHfj6wy2Q-sxcMSOg_dhCTF75qikkP/view
  file id: 1wmvHfj6wy2Q-sxcMSOg_dhCTF75qikkP

Download with the Drive confirm dance: GET `drive.usercontent.google.com/download?id=<id>`
to scrape the `uuid`, then repeat the request with `&confirm=t&uuid=<uuid>`.

**The user can change the home app on the unit**, so a third-party HOME launcher is viable.
That was the main risk and it is settled.

Settled for v1:

- **Widgets are dummy screens, except the clock.** The phone, eco, navi and Scout widgets
  are placeholders that look right and go nowhere. Only the clock shows real data.
- **Map is MapLibre with offline files, but the first pass leaves the map empty.** Get a
  working app first, then bring the map in. Do not port the mockup's dummy canvas renderer as a
  stopgap — the surface is reserved and empty until MapLibre lands. What gets ported from the
  mockup is the behaviour: one map instance, the navi window, the compass states.
- **Setup needs a permissions pane**: launcher role, location, and "install unknown apps"
  (so we can ship an updater). More permissions will follow, so build the pane to grow.
- **The status icons in the top bar reflect the connected phone.** Wired up later; for now
  they can be static. The "DCM" chip is Toyota's data module and has no equivalent here.

The mockup's CSS needs roughly **Chrome/WebView 105+** (container-query units, `inset`,
flex `gap`, `aspect-ratio`, `backdrop-filter`), which is the standing argument against ever
shipping the mockup inside a WebView shell. The app is a native Kotlin rewrite; the mockup
is the spec.

## Measurements taken off the references (2026-12-24)

Ratios are what matter, so everything is expressed in `u` (screen height / 100) after
dividing by the reference's own scale. Setup split view, from `06-setup-list-panel.png`:
category list 55u, panel 97u, scroll column **17u** (was 11u), chevron buttons 8.8u,
scroll thumb 2u wide and rounded. Sub-page return chip, from `07-clock-subpage.png`:
16u wide by 10.8u tall, inset about 0.6u in a 17u column, glyph 6u.

The return glyph is an arrow whose shaft runs right, U-turns down and comes back left,
with a filled triangular head on the upper stroke. It is not a chevron on a bent line.

No row is bold in the reference, including Clock. `strong` was an invention and is gone.

Rows are **12.6u** tall, not 13.4u. Inside a row the label sits 3.7u from the panel's left
edge and the value or switch 2.7u from its right edge; the rule under each row starts 2.4u
in and runs to the panel's right edge.

**There are no vertical rules in the split view.** The list|panel boundary is a change of
surface, not a line, and the panel|column boundary has no surface change at all: the scroll
furniture sits directly on the panel. `--col-bg` is gone.

**The panel fades.** Navy (33,39,78) at the top to (11,13,16) at the bottom, confirmed in
both 06 and 07. White text is the same brightness top and bottom, so it is a gradient in the
design and not camera vignetting. `--panel-bg` is a linear-gradient per theme.

## Split vocabulary and geometry (2026-12-25)

**The rail is the 30% category list on the left.** The strip of chevrons and the thumb at the
panel's right edge is the **scrollbar column** — 17u, owned by the panel, placed on every layout
whether or not a page is hosted. Calling the column a rail has already cost a session.

`ScrollBar` is the column's view, with `ScrollBarState` as its state: it draws itself and
hit-tests its own slots, and the split performs what it reports. The type is named `ScrollBar`
on purpose, so nobody calls it a rail again.

`SplitPage` owns the panel's rect, its surface (one gradient across panel *and* column) and the
content rect a hosted page may fill.

`RowPainter` draws the panel's rows and `ScreenPainter` draws the rail's pages, the wash and the
clock chip. Both record their touch targets as they draw, into the list the view passes them, and
the view performs them — a target cannot drift from what it looks like. Neither painter knows
what a gesture is.

`SplitGeometryTest` pins it: the column's rect is the last 17u of the width at 1024x600 and
2400x1080, and a drag on the panel moves it. Both assertions failed before the column was placed
on every layout, so treat a red run there as the column having slipped, not as a flaky test.

### The seam split — the plan, written down

`SplitView` was one class owning state, geometry, hit-testing, drawing and gestures, and none of it
was testable without a device. That is why three one-line bugs reached the unit in a row. The plan
cuts it along four seams, in three PRs:

1. **Geometry and state** — row height, slots, `maxScroll`, the reveal target, the list's paging
   index, the picker's open row. Pure functions and small holders. **Done**, in two halves
   (layout, then arithmetic): `SplitLayout`, `SplitPage`, `ScrollBar`, `SplitMath` — PRs #35, #40.
2. **Painter** — everything that draws, taking state in and touching nothing else. **Done:**
   `RowPainter` (2a, #41), `ScreenPainter` (2b, #42).
3. **Gestures** — one place that decides drag versus tap, owns the scroller and the fling, and
   turns events into intents. **Done:** `SplitGestures` (#45, `alpha-2026.12.25.1638`); the view's
   touch method is eight lines and performs `Tap`/`PageList`/`Fling`, and the chevron landing
   arithmetic is `SplitMath.pageLanding`. This was the only step that changed behaviour, so it
   carries the tap-versus-drag and paging tests.
4. **The view itself** — glue, roughly 150 lines. Not a PR of its own. **In progress:** the
   animations are out (`SplitTransitions`, #51), the hosted page is out (`HostedPage`) and the page
   geometry is in `SplitLayout.pageLeft/pageWidth`. The view is 440 → 421 lines. **The "roughly 150"
   does not hold:** the four named seams have no home for the state and the row dispatch, so without
   inventing a fifth piece the floor is about 330. The owner chose the four named seams over a
   presenter, so that is the target now.

**Each step ships its own alpha, and the owner checks that nothing looks or feels different before
the next one starts.** That rule is the point of the exercise; do not bundle two seams into one
build to save a round trip.

## Reusable split view (requirement, 2026-12-24)

The Setup split view is not Setup's. The Audio page reached from the Menu uses the same
view, so the category list + rows panel + scroll column + page transitions must be one
component driven by data, not Setup-specific code. Anything that differs between Setup and
Audio must be a data difference, not a branch inside the view. Confirmed: Audio keeps the
same furniture rules as Setup.

## The Audio app (2026-12-25)

Two views of one launcher are called **apps** for short: the **Setup app** (`SetupView`, the
split view with its category list and rows) and the **Audio app** (`AudioView`). They are not
separate applications; the names only keep the two split views apart in conversation and here.

The Audio app was rebuilt from `design/reference/audio-app/`, six screenshots of the unit:

- **The rail depends on what is playing.** With nothing playing it holds **Source** alone and
  the bar reads **Select Audio Source**. Choosing a radio source turns the bar to **Radio** and
  the rail gains **Presets, SXM Replay, Station List, Options and Sound** — six categories.
  This is the rule to copy on Android: the rail is a function of the current source, not a
  fixed list.
- **Source's panel** is a 3x2 grid of source tiles — AM, FM, SXM, USB, Bluetooth — with paging
  chevrons either side and a **Reorder** button beneath. AM and FM share one antenna glyph in
  the reference; SXM shows its wordmark, Bluetooth its blue badge. A status line above the grid
  reads **Audio Off** while nothing plays.
- **Presets** puts a now-playing header above the same 3x2 grid: band, frequency, channel name,
  then artist and title rows, and an artwork tile on the right. A satellite channel has a genre
  and artwork; a band has only its antenna. Twelve presets page six at a time — tuned ones carry
  their value and an `sxm` mark, unset ones read **(Hold Edit)** and are disabled, and the preset
  that matches what is playing is the filled one.
- **The rail is 30% of the width**, not Setup's 55u/42%: it holds short words, and 30% matches
  the reference and the Android split's 30/70.
- **The Audio app never hides the map.** Setup owns the screen; this one is glass on the map,
  rail and panel both. See "The split view is one component" for why that is a dimmed map with
  translucent columns rather than a tinted one.
- Source names are **not translated**: AM/FM/SXM/USB are acronyms and Bluetooth is a brand. The
  category names, the bar titles, Reorder and (Hold Edit) are.

Left unbuilt on purpose, because the reference does not show them: the panels behind SXM Replay,
Station List, Options and Sound (they open an empty panel carrying only the category name), a
second page of sources behind the disabled chevrons, USB and Bluetooth starting a source (both
tiles are disabled), and Reorder's reorder mode. Add these from a screenshot, not from guesswork.

The Audio app is what made the split view shared: `views/split/Split.tsx` now holds the rail,
the panel column, the row height and the surface for both apps, and Setup was moved onto it
without changing how it behaves. Nothing about the two rails is shared — Setup's pages by
flick and chevron, Audio's is a short fixed function of playback state — but the shell, the
rows and the surfaces are.

## The split view is one component

`views/split/Split.tsx` is the split view both apps wear: the rail, the panel column, the row
height and the surface. Setup and Audio supply data and panel content; they do not each render
their own chrome. This is the same shape as the Android side (`ui/split/SplitView.kt` driven by
`SplitSet`), and it is the reason Audio came next — the second user is what tells you where the
seam is.

- `Split` takes `rail` (a node: Setup passes its paged layers, Audio a list of items), the panel
  column as `children`, and an optional `overlay` for a page that slides over both.
- `SplitItem` is one category row, `SplitNav` a paging chevron that takes a row slot. Both read
  `--row-h` from the split, so the two columns stay on one grid in either app.
- `surface` is the only thing that differs: `opaque` (Setup, `--panel-bg`/`--list-bg`) and `map`
  (Audio). Setup's rail width is the default; Audio passes `railWidth="30%"`.

**The `map` surface dims the map once and puts glass on it.** It does not tint the map with a
wash. The map is near-white by day, so a wash heavy enough to carry white type is opaque enough
to be Setup's surface — which is the one thing it must not look like, and was the first attempt's
mistake. Instead `.split[data-surface='map']` lays a dark shade with a 2px blur over the whole
map, exactly as the Home grid shades it behind its tiles, and the rail (10% white) and panel (4%
white) are translucent over that shade. The map stays visible through both, the rail reads a
shade lighter than the panel, and the difference between the two columns is a change of surface,
not a rule — same rule as Setup.

## Android app (2026-12-24)

`android/` is a Kotlin, Views, single-activity project. `com.yoder`, minSdk 28, targetSdk 35,
landscape locked, immersive. Debug builds are signed with the release key so a test build can
always install over an earlier one.

- `design/Scale.kt` is the `u` system: one percent of window height, plus the seven-step type
  ladder and four-step glyph ladder from the mockup's tokens. Every measurement is a multiple.
- `design/Palette.kt` holds the four themes as data; `Theme.kt` persists the choice. Values are
  the mockup's hex, unchanged, so the two can be compared side by side.
- `ui/TopBarView.kt` draws the bar (14u, title left, then clock, then the status cluster
  against the right edge — that order, not the other way round). The clock uses tabular
  figures and is right aligned, so its right edge is pinned and only the space for a dropped
  hour digit opens on the left. Clock options (seconds, 24 hour) will be settings later.
  The title is a button: its target is the full bar height and runs 4u past the word. Tapping
  it toggles Home and Menu, in the app and in the mockup (`TopBar`'s `onTitle`).

Navigation: pages slide in from the side they live on. Home is leftmost, so it always arrives
from the left — from the Menu or from anywhere deeper — and the Menu and anything deeper arrive
from the right. The page underneath does not move, and neither does the map. 280ms decelerating
in the app, 0.34s `cubic-bezier(0.33, 0, 0.2, 1)` in the mockup (`data-enter` on `.view-layer`).
- `ui/MapBackdrop.kt` is the stand-in map, shared by every screen that sits on the map.
- `ui/CardSurface.kt` paints the card: gradient, bottom glow, hairline border, halftone band.
- `ui/menu/TileGridView.kt` is the tile grid, four across and as many rows as the list needs,
  with an optional pill beneath it. The Menu fills it with six entries now; the Apps page will
  fill the same grid with whatever is installed, so the tiles are data, not a fixed layout.
  Its unit caps against the screen width (`min(u, 0.586% of width)`), so a narrow display
  shrinks the tiles rather than reflowing them. Tuned on the grid page: 33u tiles, 4u gap,
  5u under the bar, 1u to the pill. At 1024x600 that is 198x198 tiles at x 80/302/524/746,
  rows at y 114 and 336, an 864px block with 80px side margins.
- `public/tuner.html` is the menu grid tuner, served at `/tuner.html` on the dev server. Four
  sliders — tile, gap, top, bottom, all in u — with live readouts and a 1024x600 / 2400x1080
  switch, so the numbers can be found on the mockup before either codebase changes.
  The reference sits beside the stage at the same size rather than over it: the screenshot
  is askew, so an overlay never lines up well enough to judge. `public/reference/menu.png` is
  `design/reference/01-menu-tile-grid.png` cropped to its screen (bezel 27px left, 34 right,
  40 bottom, ~1 top) and scaled to 1024x600, so both panels are directly comparable.
- `ui/HomeView.kt` draws a stand-in map and the widget frame. MapLibre replaces `onDraw` later.
  The grid rule, straight from the mockup: two equal halves, each carrying the page margin on
  all sides, so the gap where they meet is twice the edge margin and carries a 1px divider down
  its middle; stacked tiles sit one margin apart, the same as the edges. At 2400x1080 that is
  22px at the edges, 43px between the halves, 22px between stacked tiles.

Toolchain lives outside the repo and does **not** survive a sandbox reset. Rebuilding it takes
about ten minutes: a JDK 17 unpacked to `~/jdk` (Temurin from Adoptium — this image has no
`openjdk-17` package), the Android command-line tools with `platform-tools`, `platforms;android-35`
and `build-tools;35.0.0` at `~/android-sdk`, and `android/local.properties` pointing at it
(gitignored). Gradle comes from the wrapper: `./gradlew` fetches 8.9 on first run, so there is no
separate Gradle install to restore. Two traps: `unzip` is not installed (use Python's `zipfile`,
then `chmod +x` the SDK's `bin/`, because it does not restore the executable bit), and
`aapt2`/`apksigner` live under `~/android-sdk/build-tools/35.0.0`.

The three downloads, in one go, after a reset:

    curl -sL -o /tmp/jdk.tgz "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse"
    curl -sL -o /tmp/clt.zip "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
    mkdir -p ~/jdk ~/android-sdk/cmdline-tools && tar xzf /tmp/jdk.tgz -C ~/jdk --strip-components=1
    python3 -c "import zipfile;zipfile.ZipFile('/tmp/clt.zip').extractall('/home/openhands/android-sdk/cmdline-tools')"
    mv ~/android-sdk/cmdline-tools/cmdline-tools ~/android-sdk/cmdline-tools/latest
    chmod +x ~/android-sdk/cmdline-tools/latest/bin/*
    export JAVA_HOME=~/jdk ANDROID_HOME=~/android-sdk
    yes | ~/android-sdk/cmdline-tools/latest/bin/sdkmanager --licenses
    ~/android-sdk/cmdline-tools/latest/bin/sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"

**The reset takes the mockup's dev server with it, and `node_modules` survives.** `npm run dev`
on port 12000, which the host serves at
`https://work-1-xxwlgqufsefeipir.prod-runtime.all-hands.dev/`. Restart it before telling the owner
anything is reviewable — a dead URL reads as a broken build.

Verified: `./gradlew assembleRelease` produces a 4.4 MB APK, `versionName
alpha-2026.12.25.0357`, `versionCode 515757`, signed with the committed key (SHA-256 `1b538071…`).
`./gradlew testDebugUnitTest` passes 10 tests: `LaunchTest` launches and draws every screen on
API 28 and 34, `RevealTest` covers the picker-reveal geometry.

There is no emulator here — no KVM — so the app cannot be run in this environment. First run
happens on the user's phone.

## Two layout traps (2026-12-25)

- **Type in px, never sp.** `Scale` is px off the window height; `TextView.textSize =` is sp, which
  is the same number on the unit (1 px per dp) and 2.6x it on a phone. The update page shipped
  with sp and every label wrapped. Set it with `setTextSize(COMPLEX_UNIT_PX, ...)`.
- **A hosted page is measured at the panel, not at the split.** `SplitView` lays a page out
  narrower than itself (it keeps the scroll column), so `onLayout` must `measure()` it at the
  panel's width too. Measured at the full width and laid out narrower, its weighted buttons and
  right-hand column hang off the edge — "no buttons, just back" on the phone. `UpdatePageHostTest`
  fails if that returns.

## The updater (2026-12-25)

The app updates itself from this repository's releases. Four pieces, and only the last one is
Android's.

- **Source.** `GET https://api.github.com/repos/poetsandalmaker/yoder/releases/latest`,
  unauthenticated, one request per press of the button. No polling: 60 requests an hour per
  address is a manual check's budget, not a loop's.
- **The release's `versionCode` is derived from its tag, never read from the JSON.** A release
  publishes a name and an APK; `UpdateVersion.codeOf` turns `alpha-YYYY.MM.DD.HHMM` (Denver) into
  minutes since 2026-01-01 00:00 there, which is exactly the code Gradle stamped into the APK.
  The tests anchor on two builds that shipped: `…12.25.0516` → 515836 and `…12.24.1629` → 515069.
  A tag that will not parse is not an update.
- **One job at a time.** `UpdateController` owns `UpdateState` and runs the check and the
  download on a single-thread executor, posting back to the main thread. A second press while
  busy is ignored, not queued.
- **The download is written twice.** To `filesDir/updates/<tag>.apk.part`, renamed only when it is
  whole, so a dropped connection cannot leave a half APK for the installer to reject. Older
  downloads are deleted before a new one starts.
- **Installing is a system screen, and we do not draw it.** The APK goes out through a
  FileProvider (`${applicationId}.updates`, `files-path updates/`) to `ACTION_VIEW` with the
  package-archive type. Without "install unknown apps" the page says so and offers
  `ACTION_MANAGE_UNKNOWN_APP_SOURCES`; `canRequestPackageInstalls()` is wrapped, because a ROM is
  allowed to throw rather than answer.
- **Signatures are not checked by us.** Android refuses an APK signed with another key
  (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) and only this repo holds this one, so a check here would
  duplicate the platform's and could only disagree with it.

The page is `ui/update/UpdateView.kt` — a real view, because it has buttons, a notice and a
progress bar, and rows are painted on a canvas. `SplitPanel.view` names it and
`SplitView.customView` builds it; the split hosts it in the panel rect and slides it with the
same 260ms the rows get, and a view page's scroll column carries the return chip only — no paging
chevrons, because there are no rows to page.

Content, and where it parts from the mockup on purpose:

- The identity block is **Device** and **Android**, and the table has one row, **Software**
  (installed `versionName` | the release tag). The mockup's DCU/MEU ids and Audio/Navigation
  module builds are Toyota's, and this app has neither.
- The found and up-to-date notices fade by themselves; a failure waits for OK, because an error
  that disappears before it is read is not an error report.
- The confirm names the download size from the asset, and the install screen says
  **Downloading…** with a percentage. The mockup's static *Installing…* is what the system screen
  says once we have handed over — while we still have the APK in hand, we are downloading it.

Not done: no automatic check at boot, no resume of an interrupted download, no notification when
the screen is elsewhere, no localisation (the app is English only, unlike the mockup), and no map
bundle behind it.

## Test device (2026-12-24)

Primary testing is a **Pixel 6A on the latest LineageOS**, not the head unit. The unit is the
target, the phone is where we iterate. What that changes:

- **One universal APK.** `abiFilters` carries arm64-v8a and armeabi-v7a together, no ABI
  splits, minSdk 28, targetSdk current. The phone is 64-bit, the unit is 32-bit only.
- **Anything that changed between API 28 and current needs a branch**, or it will work on one
  and not the other: the home role (`RoleManager` on 29+, `ACTION_HOME_SETTINGS` on 28),
  `POST_NOTIFICATIONS` (33+), edge-to-edge (enforced 35+), back handling
  (`OnBackPressedDispatcher` covers both), and display-cutout insets (the phone has a punch
  hole, the unit has none).
- **Layout rule:** vertical metrics in `u` (height/100), horizontal metrics in percent of
  width or in `u` with clamps — never width derived from height alone. The phone's landscape
  is 2.22:1 against the unit's 1.71:1, so the same UI gets wider, not bigger. Type sizes in px
  from `u`, not sp, so the design is identical on both and ignores the phone's font scale.
- **The phone is roughly ten times the unit** and will hide every performance and memory
  mistake. The unit's limits stand: 128m heap growth limit, Mali-T720, 32-bit.
- **adb works on the phone and not on the unit.** Screenshots, `dumpsys gfxinfo` and the
  layout inspector are phone-only, so nothing counts as verified until it runs on the unit.
- **Rotation:** lock to landscape, handle `configChanges` ourselves.

## Firmware analysis (2026-12-24)

The OTA zip is an MTK block OTA: `system.new.dat.br` + `system.transfer.list`, `vendor.*`,
`boot.img`, `dtbo.img`, `scatter.txt`, `META-INF/...`. To read it: brotli-decompress the
`.new.dat.br`, then place each op's ranges from the transfer list — the numbers after the
command name are **destination block ranges in pairs**, not a count (`new 4,0,314,638,1348`
means blocks 0-313 and 638-1347, and the new data is read sequentially from the `.new.dat`).
Then read the ext4 with pytsk3 (`debugfs` needs root, which we do not have). The system
partition is system-as-root, so `build.prop` is at `/system/build.prop`.

What it says:

- **MT8163** (`tb8163p3_bsp`), **32-bit only**: `abilist=armeabi-v7a,armeabi`, no arm64.
  Every native lib we ship must have an armeabi-v7a build. Verify MapLibre still publishes
  one before the map work starts.
- Android 9 / API 28, security patch 2021-09-05, `user` build, `release-keys` — locked, no
  root, no adb. Consistent with the unit's behaviour.
- `ro.sf.lcd_density=160` (mdpi), so **1dp = 1px** and 1024x600 is also 1024x600dp.
- GLES 3.1 (`ro.opengles.version=196609`) — fine for MapLibre.
- **GMS and Play Store are installed** (`GmsCore`, `Phonesky`, `GoogleServicesFramework`,
  `FusedLocation`). A Play internal-testing track is a real update path, and the system
  WebView could in principle update.
- **WebView is 66.0.3359.158** — this is the concrete reason the WebView shell route is out:
  the mockup's CSS needs ~Chrome 105.
- Stock launcher is **`com.hcn.auto.launcher`** (`HLauncher`, priv-app, a Launcher3 fork)
  with `action.hcn.launcher.freeform.*` and its own theme engine (`com.hcn.auto.theme`,
  `AutoTheme_MD03_yufeng`). Vendor namespace is `com.hcn.*`.
- Vendor app family: `AutoCan` + `AutoCanUpgrade` (CAN bus), `AutoSwc` (steering wheel),
  `AutoRadio`, `AutoMediaPlayer`, `AutoSource`, `AutoSetting`, `AutoMcuUpgrade`, `AutoUpdate`,
  `HEQ` (DSP), `zlink6` (CarPlay/Android Auto), `drive_chat_a5l`, `AdupsFota`/`Rsota` (OTA).
- No platform signing keys in the image, only the OTA public cert. Signing as a system app is
  not achievable from this file — that idea is dead.
- RAM is not recorded in the image. Still needs confirming from the unit's About screen.

Answered since (2026-12-24):

- **RAM is 2GB.** The 256m dalvik heap in build.prop was misleading.
- **Classic Views, not Compose.** The user asked for whichever is more native; Views is the
  leaner of the two and suits an absolutely-positioned, percentage-based layout.
- **Package `yoder`, app name "Yoder".** Avoid "Toyota" in either.
- **Permissions is a page, not a wizard** — a wizard may come later. It is three switches
  (Default Home App, Location, Install Apps) that only mirror Android; tapping hands off to
  the system screen that owns the grant. Mocked up, with the system screens drawn as
  labelled stand-ins (`src/components/SystemSheet.tsx`).
- **No CAN decoder box.** Eco will eventually read a Bluetooth OBD-II dongle. Not now.
- **Map: MapLibre against their weekly planet file**, extracting scopes at chosen detail
  levels, imported by USB or downloaded. Not now — the map surface stays empty.
- **No stock apps in the Menu yet.**
- **Boot:** being the default HOME is enough; Android starts the HOME app itself. A
  BOOT_COMPLETED receiver is only needed if we are *not* home, so it is not part of v1.
