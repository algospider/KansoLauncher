# Kanso Launcher

[![CI](https://github.com/algospider/KansoLauncher/actions/workflows/ci.yml/badge.svg)](https://github.com/algospider/KansoLauncher/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/algospider/KansoLauncher?display_name=tag)](https://github.com/algospider/KansoLauncher/releases)
![Android](https://img.shields.io/badge/Android-10%2B-7CC6F8)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-5CE0A8)

**Kanso** is a distraction-free, text-first Android home launcher built with Kotlin, Jetpack Compose, and hardware-accelerated frosted glassmorphism. Engineered for 120 Hz OLED efficiency with zero background polling, inline math & quick commands, smart launch sorting, and live [AirBridge](https://github.com/algospider/AirBridge) wireless sync awareness.

---

## Highlights

- **Frosted Wallpaper Glass**: Uses Android `Window.setBackgroundBlurRadius` behind the search drawer and modal sheets, paired with 45° specular glass borders (`GlassTheme`) and a toggleable Pure AMOLED Black mode.
- **Zero-Clutter Home Canvas**: Editorial text favorites (`Move Up` / `Move Down` long-press ordering), tabular clock & battery, and an event-driven AirBridge status pill (`80 ms` local socket probe — zero periodic wakeups).
- **Persistent Search Sorting**: Switch cleanly between **`Smart`** (relevance + on-device launch frequency & recency), **`A-Z`** (with bounded haptic A–Z scrub rail above IME), and **`Recent`**.
- **Inline Math & System Commands**: Type `240*1.18` directly, open Mac storage in Android Files via `>files`, jump to sync via `>sync`, or open settings with `>kanso` or a double-tap.

---

## Architecture

```
KansoLauncher/
├── .github/workflows/
│   ├── ci.yml                 # PR & main build + unit tests
│   └── release.yml            # SemVer tag release + SHA-256 APK publishing
├── version.properties         # Single source of truth (VERSION_NAME / VERSION_CODE)
├── CHANGELOG.md
├── scripts/
│   ├── deploy.sh              # Build release APK + install via ADB + assign HOME role
│   └── release.sh             # SemVer bump, changelog update, annotated tag & push
└── app/src/
    ├── main/java/com/algospider/kansolauncher/
    │   ├── MainActivity.kt              # Thin Activity lifecycle & hardware blur host
    │   ├── data/
    │   │   ├── AppModels.kt             # Domain models & sort enums
    │   │   ├── PrefsStore.kt            # Persistent preferences & launch telemetry
    │   │   └── PackageCatalog.kt        # App indexing, scoring, sort & MathParser
    │   ├── system/SystemBridge.kt       # Battery/package receivers & AirBridge probe
    │   └── ui/
    │       ├── theme/GlassTheme.kt      # Obsidian glass tokens & specular borders
    │       ├── components/              # GlassHairline, AlphabetScrubRail, ActionSheets
    │       ├── home/HomeScreen.kt
    │       └── search/SearchScreen.kt
    └── test/java/.../SearchEngineTest.kt
```

---

## Quick Start

```bash
git clone https://github.com/algospider/KansoLauncher.git
cd KansoLauncher

# Run JVM unit tests & build R8-minified release APK
./gradlew test assembleRelease

# Deploy directly to a USB-connected Android device & set as HOME
./scripts/deploy.sh
```

## Versioning & Releases

Releases follow **Semantic Versioning** driven by [`version.properties`](version.properties):

```bash
./scripts/release.sh 2.1.0
```

Bumping updates `VERSION_CODE`, appends [`CHANGELOG.md`](CHANGELOG.md), tags `v2.1.0`, and triggers [`.github/workflows/release.yml`](.github/workflows/release.yml) to publish a signed APK and `.sha256` checksum on GitHub Releases.
