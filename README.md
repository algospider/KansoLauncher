# Kanso Launcher

Ultra-minimalist text-first Android home screen & search launcher built with Kotlin, Jetpack Compose, and frosted glassmorphism (`Window.setBackgroundBlurRadius` + directional specular glass surfaces).

## Architecture

```
app/src/main/java/com/algospider/kansolauncher/
├── MainActivity.kt               # Thin lifecycle & hardware blur host
├── data/
│   ├── AppModels.kt              # AppEntry, AppSortMode, AppUsage, QuickCommand, LauncherPrefs
│   ├── PrefsStore.kt             # Encrypted/private SharedPreferences & usage telemetry
│   └── PackageCatalog.kt         # App indexing, Smart/A-Z/Recent sorting, MathParser, commands
├── system/
│   └── SystemBridge.kt           # Battery, package & notification shade integration, AirBridge probe
└── ui/
    ├── theme/GlassTheme.kt       # Obsidian tokens, specular rim modifier, cross-window blur
    ├── components/               # GlassHairline, AlphabetScrubRail, AppActionsSheet, SettingsSheet
    ├── home/HomeScreen.kt        # Minimalist clock, live AirBridge pill, favorites & search pill
    └── search/SearchScreen.kt    # Frosted drawer, Smart|A-Z|Recent sorting, math, >commands
```

## Features

- **Frosted Wallpaper Glass**: Hardware cross-window blur behind the Search drawer and bottom sheets on Android 12+, paired with 45° specular glass borders and AMOLED pure-black toggle.
- **Zero-Clutter Home**: Clean editorial text favorites (`Move Up` / `Move Down` long-press ordering), tabular clock/battery, and event-driven AirBridge live status indicator.
- **Persistent Search Sorting**: Switch between **Smart** (relevance + launch frequency & recency), **A-Z** (with bounded haptic A–Z scrub rail), and **Recent**.
- **Inline Math & Commands**: Evaluate expressions (`240*1.18`) or launch `>files` (AirBridge Mac Files), `>sync`, `>wifi`, `>bt`, `>display`, `>storage`, `>kanso`.

## Build & Deploy

```bash
chmod +x scripts/deploy.sh
./scripts/deploy.sh
```
