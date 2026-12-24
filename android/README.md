# Yoder, the app

A launcher for the head unit: Kotlin, plain Android Views, one activity, locked to landscape.
No Compose, no XML layouts — the design is measured in `u`, one percent of the window height,
so it holds its proportions on the unit (1024x600) and on a phone with a much wider landscape.

## Build

```bash
cd android
./gradlew assembleDebug        # or: gradle assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. Debug builds are signed with the release key
on purpose, so a test build can always install over an earlier one.

Versions come from the build clock, not from a file: `alpha-YYYY.MM.DD.HHMM` in Mountain Time,
with `versionCode` as minutes since 2026-01-01 in the same zone. See `../AGENTS.md`.

## Layout

```
app/src/main/java/com/yoder/
├── MainActivity.kt        one activity, immersive, landscape
├── design/
│   ├── Scale.kt           u, the type ladder, the glyph ladder
│   ├── Palette.kt         the four themes as data
│   └── Theme.kt           the selected palette, persisted
└── ui/
    ├── TopBarView.kt      title, clock, status cluster
    └── HomeView.kt        map stand-in and the widget frame
```

## Not built yet

The widget grid's real content, the map (MapLibre), the Menu, and the settings split view —
that last one is a component of its own, shared by Setup and Audio.
