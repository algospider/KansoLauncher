# Changelog

All notable changes to **Kanso Launcher** follow [Semantic Versioning](https://semver.org/).

## [2.4.1] - 2026-12-12

### Google Play Protect Sideload Compatibility Fix & Permission-Free Now Playing
- **Removed `BIND_NOTIFICATION_LISTENER_SERVICE` (`KansoNotificationService`):** Google Play Protect Enhanced Fraud Protection automatically blocks Chrome/Files sideloaded APKs that declare `BIND_NOTIFICATION_LISTENER_SERVICE`, `BIND_ACCESSIBILITY_SERVICE`, `READ_SMS`, or `RECEIVE_SMS`. Removing the notification-listener service restores clean browser/GitHub sideloading (`AndroidManifest.xml` permissions match verified `v2.3.0` behavior).
- **Permission-Free `MediaSessionBridge` (`AudioManager`):** Migrated the Home Now Playing pill and Spotlight `>play` / `>next` controls to standard zero-permission `AudioManager.AudioPlaybackCallback` + `dispatchMediaKeyEvent`, keeping media controls active whenever audio plays without triggering Play Protect restrictions.
- **Settings, Guide & Command Cleanup:** Updated Settings Permissions (`3/3 Ready`), Kanso Guide (`>guide`), and `CommandMatcher` (`>notif` removed) to remove unreachable notification-listener prompts.

## [2.4.0] - 2026-12-12

### Categorized Settings Hub & Interactive In-App Kanso Guide
- **Navigable Settings Hub (`SettingsSheet`, `SettingsHubCards`):** Reorganized Settings from one long scroll into a macOS-style overview hub with `formationDirectionalMorph` sub-pages (**Kanso Guide & Help**, **Glass & Icons**, **Curved Dock & Folders**, **Spotlight & Finder**, **Gestures & Motion**, **Permissions & Hidden Apps**, **Updates & About**), sticky navigation header, and two-stage Back handling (`sub-page -> Hub -> close`).
- **Full In-App Kanso Guide (`KansoGuidePage`, `>guide`):** Added a filterable onboarding & reference guide (`All`, `Fixes`, `Dock`, `Gestures`, `Spotlight`, `Finder`, `Glass`), live 4-permission diagnostics (`Default Home`, `All Files`, `Usage Access`, `Notifications`) with one-tap fix actions, troubleshooting tips, and `Replay 3-Step Welcome Setup`.

### Unified Liquid Glass Design System, Clear/Tinted Icons & Notifications
- **Unified Glass Tokens (`GlassTokens`, `AdaptiveGlassBuilders`, `KansoShapes`, `KansoTheme`):** Consolidated all frosted surface fills, specular borders, corner radii, and wallpaper-adaptive tint tokens into one palette hierarchy across Home, Curved Dock, Spotlight, Finder, Settings, and Setup.
- **Icon Finishes & Third-Party Icon Packs (`MonochromeIconExtractor`, `IconPackLoader`):** Added `Original`, `Clear`, `Mono`, and `Tinted` Liquid Glass icon styling alongside Android icon pack support.
- **Live Notification Badges & Now Playing (`KansoNotificationService`, `MediaSessionBridge`):** Added optional unread icon dots/counts, long-press notification peek cards (`AppNotificationPeekCard`), Home playback controls, and `>play`/`>next` Spotlight actions.

### Finder Quick Look, Spotlight Evaluators & Platform Polish
- **Finder Quick Look (`FinderQuickLookSheet`, `FinderPreviewLoader`):** Built inline previews for APKs, images, JSON, logs, and source files inside Finder.
- **Spotlight Power Additions (`SpotlightExtras`):** Added `#hex`/`rgb(...)` live color swatches, `epoch`/date conversions (`now + 5d`), Private Space controls (`PrivateProfileHelper`), and pinned app shortcuts (`PinShortcutConfirmActivity`).
- **Gestures, Performance & Readable README:** Added configurable double-tap, swipe-down, and pinch-in actions, shipped ART `baseline-prof.txt`, and simplified `README.md` with refreshed screenshots.

## [2.3.0] - 2026-12-12

### Formation Motion, Speed Control & Calibrated Mechanical LRA Haptics
- **Formation-Inspired Motion Choreography (`FormationMotion`, `MotionTokens`):** Unified disappearing-to-reappearing transformation transitions across Home, Curved Dock folders, Finder breadcrumbs/directory navigation (`FinderDirectoryPane`), Spotlight commands, Settings portals, and Setup sheets using hardware-composited scale, slide, elevation, and container transforms.
- **Global Animation Speed Controller:** Added persistent `animationSpeed` (`35%..150%`, defaulting to `65%` Mechanical cadence) with quadratic spring stiffness + tween duration scaling (`LocalAnimationSpeed`), plus **Slow 40%**, **Mechanical 65%**, and **Crisp 115%** quick presets and a continuous slider in Settings -> Gestures & System.
- **Hardware-Calibrated LRA Haptics (`KansoHaptics`):** Switched Dock wheel detents, curve handles, sliders, scrubbers, boundaries, and morph portals to Android `VibrationEffect.Composition` primitives tuned for modern linear resonant actuators (`PRIMITIVE_CLICK`, `PRIMITIVE_LOW_TICK`, `PRIMITIVE_TICK`), eliminated double-fired pre-overlay clicks and same-frame boundary cancellations, and removed generic vertical list scroll spam.
- **Exclusive Dock Folder Membership:** Filtered Dock folder app pickers (`DockFolderManagerRow`, `FolderActionsSheet`) via `SearchEngine.availableAppsForFolderPicker` so apps already inside one folder do not appear in other folders' Add lists while remaining manageable from their own folder or `AppActionsSheet`.

## [2.2.0] - 2026-12-12

### Play Protect Security Hardening & Sideload Fix
- **Root-caused & fixed Android Play Protect `"App blocked"` warning:**
  - Replaced ephemeral debug certificate signing in CI with persistent `CN=AlgoSpider` RSA 4096-bit APK Signature Scheme v3 signing (`keystore.properties` / CI secrets).
  - Removed `REQUEST_INSTALL_PACKAGES` and in-app self-installer APK drops; update checks (`>update`) now open verified HTTPS GitHub Releases directly.
  - Removed `BIND_ACCESSIBILITY_SERVICE` (`KansoAccessibilityService`) and `EXPAND_STATUS_BAR`, which triggered Google Play Protect's Enhanced Fraud Protection sideload block (`enable_ecm=true`) on Android 14–17. Verified on Galaxy S25 (`Android 17`) that GitHub/Files sideloading now clears Google Play Protect cloud verification cleanly (`"This app looks safe"`).
  - Reassigned Home swipe-down gesture to keyboard-focused Spotlight search (matching iOS/macOS pull-down ergonomics alongside browse-first swipe-up).

### Dock Folders, Usage-Weighted Rolling & GitHub In-App Update Checks
- Added **Dock Folders** (`DockFolder`, `DockItem`, `DockFolderCoordinator`, `FolderActionsSheet`) with full CRUD (create, rename, reorder, toggle membership, delete): grouped apps collapse into a 2×2 Liquid Glass mosaic tile and expand directly **inside the same Curved Dock wheel** with interactive back pill exit.
- Added **Android 14-day Usage Ranking (`UsageStatsBridge`)** and **usage-weighted Dock rolling**, subtly cushioning pinned/most-used favorites while skimming faster past rarely used apps, plus updated adaptive monochrome/Liquid Glass launcher icon.
- Added **GitHub Release Update Checker** (`GitHubUpdateRepository`, `UpdatesGroupCard`, `>update` command) with Semantic Versioning comparison (`UpdateChecker`) and HTTPS-only enforcement.

### Clean Multi-Module Architecture (11 Modules)
- Refactored the monolithic `:app` package into a compile-time Clean Architecture + UDF DAG across `:core:domain`, `:core:system`, `:core:data`, `:core:designsystem`, `:core:state`, `:feature:home`, `:feature:spotlight`, `:feature:finder`, `:feature:settings`, `:feature:setup`, and `:app`, keeping every source and test file compact under ~480 lines.

## [2.1.0] - 2026-12-12

### Architecture & System Design
- Overhauled codebase into a strict Unidirectional Data Flow (UDF) architecture across `domain/` (100% pure Kotlin with `Models`, `Gateways`, `SearchEngine`, `SpotlightEvaluator`, `CommandMatcher`), `data/` (`PrefsRepository`, `AppIconCache`, `LauncherCatalogRepository`), `system/` (`SystemBridge`, `KansoAccessibilityService`), and `ui/` (`LauncherUiState`, `LauncherStore`, `LauncherViewModel`, `theme`, `components`, `home`, `search`), wired via `KansoApp`.
- Moved all `SharedPreferences` reads/writes onto `Dispatchers.IO` under coroutine `Mutex` serialization (`PrefsRepository`) and added bounded `LruCache<String, ImageBitmap>` icon decoding with in-flight deduplication and `onTrimMemory` trimming (`AppIconCache`).
- Upgraded Android Gradle config to `compileSdk = 36` / `targetSdk = 36`, added `lifecycle-runtime-compose` and `lifecycle-viewmodel-compose`, removed the hidden-API ProGuard suppression hack, and tightened manifest security (`usesCleartextTraffic="false"`, `data_extraction_rules`, `backup_rules`).

### Icon-Only Dock, File Finder, Grid Spotlight & Liquid Glass Transparent Theme
- Replaced the vertical pinned-app Home list with a clean open wallpaper canvas, unobtrusive Liquid Glass corner controls (`HomeCornerControls`: toggleable Date pill -> Calendar and conditional AirBridge pill, removing the top-right Settings icon for pure minimalism while double-tap / `>kanso` open Settings), and floating horizontal `MacCurvedDock`.
- Built **signed curved rolling Dock** (`MacCurvedDock`) with independently toggleable **Finder** and **Spotlight** Liquid Glass anchors *(swipe-up Spotlight stays active regardless)*, signed **Dock Curve** (`-100%` inverted U-bowl through `0%` flat to `+100%` deep crescent arch, adjustable via Settings slider or the Home drag handle), full-screen vertical **Dock Height** placement (`0%` Bottom to `100%` Top), customizable **Center Zoom** (`100%–165%`), **Dock Icon Size** (`85%–115%`), optional centered app label badge, and automatic smooth roll-back to default apps on Home return.
- Added **Initial Setup Screen** (`SetupScreen`), a zero-flash 3-step Liquid Glass onboarding flow gated on `isPrefsLoaded` with live theme/transparency/curve preview, `ROLE_HOME` / `All Files` / Accessibility Shade bridge setup, and gesture walkthrough *(replayable anytime from Settings)*.
- Reorganized **Kanso Settings** (`SettingsSheet`) into 4 focused groups (**Glass & Transparency**, **Curved Dock**, **Spotlight & Finder**, **Gestures & System**) with **`Glass Transparency` (`0%–100%`)**, `0%–95%` scrim, Finder default layout & dotfiles toggles, Home date pill toggle, `Done` pill, and single-Back dismissal.
- Built real **File System Finder** (`FinderScreen`, `FinderEngine`, `FileRepository`, `FileProvider`, `FileActionsSheet`) accessible in 1 tap from Dock Finder or `>finder`: real device storage navigation, Quick Locations sidebar/pills, breadcrumbs, **List | Grid** toggle, **Name | Date | Size** sorting, dotfiles toggle, Create Folder, Open / Open With / Share / Rename / Copy Path / Delete, Android 11+ `MANAGE_EXTERNAL_STORAGE` / Android 10 `READ_EXTERNAL_STORAGE` permission gating, and `StatFs` status footer.
- Upgraded **Spotlight** (`SearchScreen`) into the unified macOS floating app-grid + command launcher (swipe-up opens grid cleanly; Dock Spotlight opens keyboard-ready), combining **Quick Recents**, multi-column App Grid, `GridAlphabetScrubRail`, `Smart | A-Z | Recent` sort, inline math/units (`SpotlightEvaluator`), `>` quick commands (`CommandMatcher`), Web Search, and clean glass `WindowCloseButton` chrome (removing decorative traffic-light dots).
- Added **Liquid Glass Transparent Theme** (`GlassThemeMode.LIQUID` default alongside `OBSIDIAN` and `AMOLED` in `SettingsSheet`), diagonal optical refraction, double-edge specular borders, `WallpaperColors` chromatic glow, and soft optical text shadows (`rememberGlassTextShadow`), backed by `FinderEngineTest` and `FinderAndEdgeCasesTest`.

### Obsidian Spotlight Glass UI & Motion
- Redesigned Home and Spotlight around an **Obsidian Spotlight Glass** aesthetic with responsive desktop/tablet constraints (`widthIn(max = 560.dp)` Home dock, centered `widthIn(max = 640.dp)` floating Spotlight window on `>= 600.dp`).
- Upgraded pinned favorites dock to up to **8** icon-badged rows (`AppIconBadge` with Work/Private badges) and dynamic intent-based first-run seeding, removing hardcoded personal/OEM package seeds.
- Added `LocalReducedMotion` (`ANIMATOR_DURATION_SCALE`), `MotionTokens`, `PredictiveBackHandler` scale/alpha choreography, segmented sort strip transitions, press micro-interactions, and `LazyColumn` `animateItem()` placement animations.
- Added hardware keyboard navigation (`Escape`, `ArrowUp`/`ArrowDown`, `Enter`/`NumPadEnter`), inline unit conversion (`SpotlightEvaluator` for length, mass, temperature, data, and time plus `% of` math), `>lock` (Accessibility-gated), `>wallpaper`, and `>battery` commands, and scrollable `SettingsSheet` with `FlowRow` hidden-app restoration.

### Zero-Fake-UI Cleanup
- Removed hardcoded `"Galaxy S25"` storage text (`>storage` now formats real `StatFs` free/total GB) and hardcoded `com.google.android.documentsui` package assumptions (`>files` now resolves DocumentsUI dynamically).
- Gated **AirBridge** status pill and `>sync`/`>files` commands on actual `com.algospider.airbridge` installation, **Flashlight** pill and `>torch` on real `CameraManager` flash availability/state, and **Set Default Home** chip / `>default` on `RoleManager.ROLE_HOME`.
- Replaced silent intent failures with honest `UiEffect.Toast` / `LaunchFailed` feedback and removed unused UI helpers (`GlassSectionBar`).

### Native Android Feature Bridges & Platform Fixes (Android 14–17)
- Migrated app discovery and launching to `LauncherApps` with Work Profile & Android 15+ Private Space (`ACCESS_HIDDEN_PROFILES`) support, `LauncherApps.Callback` debounced updates, and `ShortcutInfo` App Shortcuts in `AppActionsSheet` when Kanso holds `ROLE_HOME`.
- Fixed `singleTask` + `CATEGORY_HOME` `onNewIntent` overlay/IME desync and added mutually exclusive root/Search/sheet Back & Predictive Back handling (`enableOnBackInvokedCallback="true"`).
- Scoped `TIME_TICK`, `BATTERY_CHANGED`, `ConnectivityManager.NetworkCallback`, `CameraManager.TorchCallback`, `WindowManager.addCrossWindowBlurEnabledListener`, and `WallpaperManager.OnColorsChangedListener` strictly to `onStart()`/`onStop()` with split `RECEIVER_NOT_EXPORTED` / `RECEIVER_EXPORTED` flags.
- Added dynamic cross-window blur fallback and `WallpaperColors` light-wallpaper contrast adaptation, density-independent `48.dp` Home swipe handling, keyboard-safe `FocusRequester` timing, anti-backspace auto-launch guard, header-offset-aware `AlphabetScrubRail`, optional `KansoAccessibilityService` shade helper (with Android 13+ Restricted Settings prompt), and Android 17 (`SDK_INT >= 37`) `ACCESS_LOCAL_NETWORK` handling for AirBridge.

## [2.0.0] - 2026-12-12

### Added
- Hardware live cross-window wallpaper blur (`Window.setBackgroundBlurRadius`) with directional 45-degree specular glass borders (`GlassTheme`).
- Modular layered architecture across `data/`, `system/`, and `ui/{theme,components,home,search}/`.
- Persistent **Smart | A-Z | Recent** search sorting backed by on-device launch telemetry (`PrefsStore`).
- Built-in inline math expression parser and `>files`, `>sync`, `>wifi`, `>bt`, `>display`, `>storage`, `>kanso` commands.
- Long-press `Move Up` / `Move Down` home favorite reordering and `AirBridge` live socket status pill.
- GitHub Actions CI & automated tagged APK releases (`v*.*.*`).
