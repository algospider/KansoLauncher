<div align="center">

# Kanso Launcher

**Minimal macOS-inspired Android home launcher engineered with Jetpack Compose, Liquid Glass transparency, a `-100%..+100%` full-height curved rolling Dock, unified Spotlight search, and floating File Finder.**

[![CI](https://github.com/algospider/KansoLauncher/actions/workflows/ci.yml/badge.svg)](https://github.com/algospider/KansoLauncher/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/algospider/KansoLauncher?display_name=tag&color=7CC6F8)](https://github.com/algospider/KansoLauncher/releases)
![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029%E2%80%9337)-5CE0A8)
![Kotlin](https://img.shields.io/badge/Kotlin-Pure%20UDF-7CC6F8)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-120%20Hz%20Material%203-7CC6F8)

[**Download Latest Release APK**](https://github.com/algospider/KansoLauncher/releases/latest) · [**Showcase**](#showcase) · [**Grouped Settings**](#grouped-settings-architecture) · [**Gestures & Commands**](#gestures--commands) · [**Platform Engineering**](#android-platform-fixes)

</div>

---

## Showcase

Real on-device captures running Kanso Launcher on Samsung Galaxy S25 (`120 Hz` AMOLED):

<div align="center">
<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/home_curved_arch.png" width="240" alt="Kanso Home Curved Arch Dock"/><br/>
      <sub><b>Curved Arch Dock (+70%)</b><br/>Clean wallpaper, icon-only rolling wheel &amp; LRA haptics</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/home_inverted_bowl.png" width="240" alt="Kanso Home Inverted U-Bowl"/><br/>
      <sub><b>Inverted Bowl (-85%) &amp; Height</b><br/>Custom vertical placement anywhere Bottom to Top</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/setup_welcome.png" width="240" alt="Kanso Initial Setup Screen"/><br/>
      <sub><b>3-Step Liquid Glass Setup</b><br/>Live finish/transparency preview &amp; system bridges</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/spotlight_search.png" width="240" alt="Kanso Floating Spotlight Grid"/><br/>
      <sub><b>Floating Grid Spotlight</b><br/>Quick Recents, A–Z rail, inline math/units &amp; <code>&gt;cmd</code></sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/finder_files.png" width="240" alt="Kanso Floating File System Finder"/><br/>
      <sub><b>File System Finder</b><br/>Live storage browsing, List/Grid, CRUD &amp; Share</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/settings_grouped.png" width="240" alt="Kanso Grouped Glass Settings"/><br/>
      <sub><b>Grouped Glass Settings</b><br/>Transparency, curved Dock, Spotlight/Finder &amp; system</sub>
    </td>
  </tr>
</table>
</div>

---

## Highlights

- **Signed Curved & Full-Height Liquid Glass Dock (`MacCurvedDock`)**:
  - Bend cleanly from **`-100%` (inverted U-bowl)** through **`0%` (flat bar)** to **`+100%` (deep crescent arch)** via Settings or the subtle Home thumb handle, with crisp mechanical LRA detent ticks.
  - Slide **Dock Height** anywhere vertically from **`Bottom (0%)`** to **`Top (100%)`**, dial **Center Zoom (`100%–165%`)**, scale **Icon Size (`85%–115%`)**, toggle the floating centered app name pill, and independently enable or hide the **Finder** and **Spotlight** end buttons *(swipe-up always opens Spotlight)*.
  - Icon-only rolling wheel across all installed apps (pinned favorites first + Smart frequency/recency order), auto-returning smoothly to default apps whenever returning Home.
- **Customizable Glass & Transparency Engine (`GlassTheme`)**:
  - Switch live between **`Liquid`**, **`Obsidian`**, and **`AMOLED`**, dial **Glass Transparency (`0%–100%`)**, toggle hardware `Window.setBackgroundBlurRadius` (`64 px` cap), and tune **Wallpaper Scrim (`0%–95%`)** with `WallpaperColors` chromatic rim highlights.
- **Guided First-Run Setup (`SetupScreen`)**:
  - Zero-flash 3-step Liquid Glass onboarding gated on async preferences load (`isPrefsLoaded`), letting new users choose glass style & curve live, grant `ROLE_HOME` / `All Files` / `Usage Access` bridges, and learn core navigation (`Replayable` anytime from Settings).
  - Create **Dock Folders** (e.g., *Work*, *Media*, *Finance*) in `>dock`, collapsing foldered apps into crisp 2×2 glass mosaic tiles that **open right inside the Curved Dock wheel**.
- **Distraction-Free Open Home Canvas**:
  - Zero redundant clock, battery, or signal widgets; zero corner settings icon on Home (optional top-left **Date** chip -> Calendar, conditional **AirBridge** pill only if installed, and conditional **Flashlight · On** / **Set Default Home** chips).
- **Floating File System Finder (`FinderScreen` + `FileRepository`)**:
  - On-device file browser for `/storage/emulated/0`, Quick Locations (`Home`, `Downloads`, `Documents`, `DCIM`, `Pictures`, `Music`, `Movies`), conditional **Mac Drive (AirBridge)**, and **Android Files**, with interactive breadcrumbs, **List | Grid** toggle, **Name | Date | Size** sorting, `.*` hidden dotfiles toggle, **New Folder**, Open / Open With… / Share (`FileProvider`) / Rename / Copy Path / Delete, and live `StatFs` capacity status.
- **Floating Grid Spotlight (`SearchScreen`)**:
  - Combines **Quick Recents**, multi-column App Grid, `GridAlphabetScrubRail`, persistent **`Smart` | `A-Z` | `Recent`** sorting, recursive-descent math & unit conversion (`SpotlightEvaluator`), **`>` Quick Commands** (`CommandMatcher`), Web Search fallback, hardware keyboard navigation (`Esc`/`↑`/`↓`/`Enter`), and `PredictiveBackHandler`.

---

## Grouped Settings Architecture

Double-tap open Home wallpaper or type **`>kanso`** in Spotlight to access 4 structured customization cards:

| Group | Controls Included |
| --- | --- |
| **Glass & Transparency** | `Liquid` / `Obsidian` / `AMOLED` theme, **Glass Transparency (`0%–100%`)**, **Wallpaper blur**, **Wallpaper Scrim (`0%–95%`)** |
| **Curved Dock** | **Dock Curve (`-100%..+100%`)**, **Dock Height (`Bottom..Top`)**, **Dock Center Zoom (`100%–165%`)**, **Dock Icon Size (`85%–115%`)**, centered label toggle, **Finder** & **Spotlight** Dock button toggles |
| **Spotlight & Finder** | **Spotlight App Sort (`Smart` / `A-Z` / `Recent`)**, auto-launch single match, auto-open keyboard, **Finder Layout (`List` / `Grid`)**, show hidden dotfiles (`.*`) |
| **Gestures & System** | Top-left **Date pill** toggle, mechanical **Haptics** toggle, AirBridge pill toggle *(when installed)*, **Default Home (`ROLE_HOME`)**, **App Usage Ranking Access**, **Welcome & Setup Guide**, **Updates & About** *(GitHub check)*, Hidden apps restore |

---

## Gestures & Commands

| Gesture / Input | Action |
| --- | --- |
| **Roll Dock horizontally** | Browse installed apps along the curved glass wheel with center magnification and detent haptics; returning Home auto-rolls back to default apps |
| **Drag tiny glass handle under Dock** | Directly reshape Dock curve from **`-100%` (bowl)** through **`0%` (flat)** to **`+100%` (arch)** |
| **Tap any visible Dock app** | Launch in **1 tap** |
| **Swipe up / down on Home** | Open floating **Spotlight** (`Swipe Up` browse-first, `Swipe Down` keyboard-ready; always works even if Dock Spotlight button is disabled) |
| **Tap a Dock Folder** | Expand foldered apps **inside the same Curved Dock wheel** *(tap back pill, wallpaper, or Back to close)* |
| **Tap Dock Finder** / **`>finder`** | Open floating **Finder** file system browser |
| **Double-tap Home background** / **`>kanso`** | Open **Kanso Settings** |
| **Long-press app** *(Dock or Spotlight)* | App Shortcuts *(when `ROLE_HOME`)*, Move Left/Right in Dock, Pin/Unpin (up to 8), App Info, Hide, Uninstall |
| **Long-press file/folder** *(Finder)* | Open, Open With…, Share, Rename, Copy Path, Delete |
| **`Esc` / `↑` / `↓` / `Enter`** *(hardware keyboard)* | Dismiss overlay, move Spotlight focus, or activate item |
| **`24 * 15% + 12`**, **`100 km to mi`**, **`68 F to C`** | Inline math, percentages & unit conversion with copy result |
| **`>finder`**, **`>dock`**, **`>update`**, **`>torch`**, **`>timer`**, **`>volume`** | Open Finder, Dock Folders/Manager, GitHub updater, toggle flashlight, start timer, or Volume panel |
| **`>wifi`**, **`>bt`**, **`>display`**, **`>wallpaper`**, **`>battery`**, **`>storage`**, **`>alarms`**, **`>settings`** | Direct jump to Android system panels, storage (`StatFs`), battery telemetry & settings |
| **`>sync`** / **`>files`** *(AirBridge installed)* | Open AirBridge wireless sync or browse Mac storage in Android Files |

---

## Native Android Feature Bridges

- **Multi-Profile Catalog & App Shortcuts (`LauncherApps`)**: Discovers apps across Personal, Work, and Android 15+ Private Space profiles (`ACCESS_HIDDEN_PROFILES` + `LauncherApps.getLauncherUserInfo`), reacts to `LauncherApps.Callback` updates, launches with `startMainActivity` bounds, and queries `ShortcutInfo` shortcuts when holding `ROLE_HOME`.
- **Default Home Role (`RoleManager.ROLE_HOME`)**: In-app role check and direct system chooser integration.
- **Hardware Flashlight (`CameraManager`)**: Tracks torch availability and state via `TorchCallback` with zero runtime camera permission required.
- **Usage-Weighted Dock & Adaptive Wheel Rolling (`UsageStatsBridge`)**: Ranks Dock apps and folders with 14-day Android `UsageStatsManager` screen-time telemetry combined with in-launcher recency, gently cushioning top favorites while accelerating smoothly past rarely used apps.
- **Session-Scoped System Telemetry**: `ConnectivityManager.NetworkCallback`, `BatteryManager`, and `StatFs` lifecycle-scoped strictly to `onStart()`..`onStop()`.
- **Play-Protect-Clean Security Posture**: Signed with persistent `CN=AlgoSpider` RSA 4096-bit release certificates (v3 scheme), HTTPS-only `network_security_config`, and zero `BIND_ACCESSIBILITY_SERVICE` or `REQUEST_INSTALL_PACKAGES` triggers.
- **AirBridge Local Network Awareness (Android 17 / SDK 37)**: Checks `com.algospider.airbridge`, probes `127.0.0.1:8787` on `Dispatchers.IO`, and guards `ACCESS_LOCAL_NETWORK` cleanly.

---

## Android Platform Fixes

1. **`singleTask` + `CATEGORY_HOME` + `onNewIntent` Overlay Desync:** Calls `setIntent(intent)`, preserves active `Setup` until completed, clears overlays via `onHomeIntent()`, and resets focus/IME (`LocalFocusManager` + `LocalSoftwareKeyboardController`).
2. **Android 14–16+ Receiver Export Flags & Background Wakeups:** Registers receivers via `ContextCompat.registerReceiver` strictly inside `onStart()`/`onStop()` (`RECEIVER_NOT_EXPORTED` for system broadcasts, `RECEIVER_EXPORTED` only for AirBridge).
3. **Android 15/16 Mandatory Edge-to-Edge & IME Focus Races:** Coordinates `onGloballyPositioned` + `withFrameNanos { }` before requesting focus and explicitly clears IME on close.
4. **Predictive Back (`OnBackInvokedCallback`) & Modal Dialog Back Handling:** Uses root no-op `BackHandler`, live `PredictiveBackHandler` scale/alpha transitions on Search & Finder, and `Dialog`-scoped `BackHandler` inside `ModalBottomSheet` (`skipPartiallyExpanded = true`).
5. **`LauncherApps` Multi-Profile & Android 15 Private Space:** Queries `getProfiles()`, `getActivityList()`, and `ShortcutInfo` with `ACCESS_HIDDEN_PROFILES` and `RoleManager.ROLE_HOME`.
6. **Live Blur & Contrast Fallbacks:** Subscribes to `addCrossWindowBlurEnabledListener` (API 31+) and `WallpaperColors`, capping hardware blur at `64 px` with safe contrast fallbacks.
7. **Zero Sideload Fraud Triggers:** Removed `REQUEST_INSTALL_PACKAGES` and `BIND_ACCESSIBILITY_SERVICE` so sideloaded GitHub Releases clear Google Play Protect cloud scan (`This app looks safe`) without Enhanced Confirmation blocks, using clean HTTPS browser update flows instead.
8. **Android 17 (SDK 37) Local Network & Large-Screen Adaptive UI:** Guards `ACCESS_LOCAL_NETWORK` on `SDK_INT >= 37`, uses `BoxWithConstraints` + `widthIn`, and avoids `MessageQueue` reflection.
9. **Icon Caching, Smooth Scrubbing & Gesture Isolation:** Bounded IO-decoded `AppIconCache` (`onTrimMemory`), density-independent `48.dp` Home swipe threshold, non-conflicting curve drag handle clearance, and asymmetric `LazyRow` padding keeping the centered icon under the arch apex regardless of enabled end buttons.

---

## Install

Download the latest signed APK (`KansoLauncher-v*-release.apk`) from **[GitHub Releases](https://github.com/algospider/KansoLauncher/releases/latest)** (`Android 10+`), install on your device, walk through the 3-step **Welcome Setup**, and set **Kanso** as your default Home app.
