<div align="center">

# Kanso Launcher

**A calm, Liquid Glass curved-dock launcher for Android — fast Spotlight search, real Finder browsing, and zero clutter.**

[![Release](https://img.shields.io/github/v/release/algospider/KansoLauncher?label=Release&style=flat-square)](https://github.com/algospider/KansoLauncher/releases/latest)
[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/algospider/KansoLauncher)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20Material%203-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](docs/ARCHITECTURE.md)

[Download APK](https://github.com/algospider/KansoLauncher/releases/latest) · [Architecture](docs/ARCHITECTURE.md) · [Changelog](CHANGELOG.md)

</div>

---

## Screenshots

| Home · Curved Arch | Home · Inverted Bowl | Spotlight Search |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home_curved_arch.png" width="240" alt="Home Curved Arch" /> | <img src="docs/screenshots/home_inverted_bowl.png" width="240" alt="Home Inverted Bowl" /> | <img src="docs/screenshots/spotlight_search.png" width="240" alt="Spotlight Search" /> |

| Finder & Quick Look | Categorized Settings | Welcome Setup |
| :---: | :---: | :---: |
| <img src="docs/screenshots/finder_files.png" width="240" alt="Finder" /> | <img src="docs/screenshots/settings_grouped.png" width="240" alt="Settings Hub" /> | <img src="docs/screenshots/setup_welcome.png" width="240" alt="Welcome Setup" /> |

---

## Highlights

- **Curved Tactile Dock** — Roll apps along an adjustable arch or bowl (`-100%` to `+100%`), adjust height from Bottom to Top, organize apps into Dock Folders, and feel mechanical haptic detents as centered icons zoom.
- **Unified Liquid Glass** — Adaptive glass surfaces (`Liquid`, `Obsidian`, pure `AMOLED`), adjustable transparency, Android icon packs, and `Original`, `Clear`, `Mono`, or `Tinted` icon finishes.
- **Spotlight Search & Power Bar** — Rank apps by 14-day Android usage (`Smart`, `A-Z`, `Recent`), run `>` quick toggles, compute math/units, preview `#hex`/`rgb` colors, and convert unix `epoch` timestamps or date offsets (`now + 5d`).
- **Finder + Quick Look** — Browse internal storage roots (`Storage`, `Downloads`, `Documents`, `Pictures`, `Recent`) and preview APKs, images, JSON, and source files right inside the sheet.
- **Live Notification Badges & Now Playing** — Optional unread dots/counts, long-press notification peeks, and a Home media controller pill.
- **Categorized Settings & Kanso Guide** — Clean Settings Hub with dedicated sub-pages plus a searchable **Kanso Guide & Help** page (`>guide`) with one-tap permission diagnostics so you never get stuck.
- **In-App Updates** — Check GitHub Releases and launch APK downloads directly from **Settings → Updates & About**.

---

## Gestures & Spotlight Cheat Sheet

| Input | Action |
| :--- | :--- |
| **Swipe Up** anywhere | Open Spotlight search & instant commands |
| **Swipe Down** on Home | Pull down Notification Shade (customizable) |
| **Double-Tap** open wallpaper | Open Settings Hub (customizable in **Gestures & Motion**) |
| **Pinch In** on wallpaper | Trigger customizable shortcut (default: Off / Spotlight / Finder / Torch) |
| **Drag Curved Dock** | Roll through apps & folders with center magnification |
| **Long-Press** any app icon | Open app shortcuts, notification peek, Pin to Dock, or Hide |
| `>guide` / `>kanso` / `>wifi` | Jump straight to Kanso Guide, Settings, or system toggles |
| `1280 * 1.18`, `#1E88E5`, `now + 5d` | Live calculator, unit converter, color swatch, and date/epoch helper |

---

## Permissions (All Optional)

| Permission | What it unlocks |
| :--- | :--- |
| **Default Home Launcher** | Keeps the system Home button inside Kanso and enables Android app shortcuts |
| **App Usage Access** | Ranks apps in Spotlight and the Curved Dock using real 14-day screen time |
| **All Files Access** | Enables folder browsing and Quick Look previews inside Finder |
| **Notification Access** | Powers live icon unread counts, long-press peeks, and the Now Playing pill |

---

## Install & Build

### Install APK
1. Download the latest signed APK from [**GitHub Releases**](https://github.com/algospider/KansoLauncher/releases/latest).
2. Open the APK on your Android device (Android 10+) and allow installation.
3. Check new versions and release notes anytime from **Settings → Updates & About**.

### Build from Source

```bash
git clone https://github.com/algospider/KansoLauncher.git
cd KansoLauncher
./gradlew test lintDebug assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`. See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the multi-module clean architecture (`app`, `core:*`, `feature:*`).
