# Kanso Launcher

[![CI](https://github.com/algospider/KansoLauncher/actions/workflows/ci.yml/badge.svg)](https://github.com/algospider/KansoLauncher/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/algospider/KansoLauncher?display_name=tag)](https://github.com/algospider/KansoLauncher/releases)
![Android](https://img.shields.io/badge/Android-10%2B-7CC6F8)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-5CE0A8)

**Kanso** is a distraction-free, text-first Android home launcher built with Kotlin, Jetpack Compose, and hardware-accelerated frosted glassmorphism. Designed for 120 Hz OLED smoothness with zero background polling, inline math & `>` commands, persistent search sorting, and live [AirBridge](https://github.com/algospider/AirBridge) wireless sync awareness.

---

## Install from Releases

Download the signed release APK (`KansoLauncher-v*-release.apk`) directly from **[GitHub Releases](https://github.com/algospider/KansoLauncher/releases/latest)** (`Android 10+`, API 29+), install it on your phone, and choose **Kanso** as your default Home app.

---

## Design & Capabilities

- **Frosted Wallpaper Glass**: Uses Android `Window.setBackgroundBlurRadius` behind the search drawer and modal sheets, paired with 45° specular glass borders (`GlassTheme`) and a toggleable **Pure AMOLED Black** mode.
- **Zero-Clutter Home Canvas**: Editorial text favorites, tabular clock/date & battery telemetry, and an event-driven AirBridge status pill (`80 ms` local socket check on resume/broadcast — zero periodic wakeups).
- **Persistent Search Sorting**: Switch cleanly between **`Smart`** (relevance + on-device launch frequency & recency), **`A-Z`** (with a bounded haptic A–Z scrub rail above the keyboard), and **`Recent`**.
- **Built-In Math & Command Palette**: Evaluate arithmetic directly in the search bar (e.g., `240*1.18`, `1920/16`) or type `>` commands for system tools and AirBridge workflows.

---

## Gestures & Commands

| Gesture / Command | Action |
| --- | --- |
| **Swipe up** / **Tap search bar** | Open frosted search drawer with keyboard focus |
| **Swipe down** | Expand Android notification shade |
| **Double-tap home** or **`>kanso`** | Open Kanso settings (wallpaper blur, AMOLED mode, pinned & hidden apps) |
| **Long-press favorite** | Reorder (`Move Up on Home` / `Move Down on Home`), unpin, hide, or open App Info |
| **`>files`** | Open paired Mac drive directly in Android's **Files** app via AirBridge |
| **`>sync`** | Launch **AirBridge** wireless sync & dual storage dashboard |
| **`>wifi`**, **`>bt`**, **`>display`**, **`>storage`**, **`>settings`** | Jump directly to Android system settings screens |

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

## Build from Source

Requires **Java 21** and Android SDK (optional `adb` on PATH for device install):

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
./scripts/release.sh 2.0.1
```

Bumping updates `VERSION_CODE`, appends [`CHANGELOG.md`](CHANGELOG.md), tags `vX.Y.Z`, and triggers [`.github/workflows/release.yml`](.github/workflows/release.yml) to publish the signed APK and `.sha256` checksum on GitHub Releases.
