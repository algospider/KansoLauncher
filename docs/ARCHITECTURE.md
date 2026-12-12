# KansoLauncher Architecture

KansoLauncher is organized into a strict multi-module Clean Architecture + UDF DAG enforced at compile time by Gradle, with focused, modular Kotlin files (every source and test file kept compact and single-purpose under ~480 lines).

## Module Dependency Graph

```text
                       :app (Composition Root: KansoApp, MainActivity, KansoHost, KansoOverlayModals, LauncherViewModel)
          /      /       |         |          \         \
:feature:home :feature:spotlight :feature:finder :feature:settings :feature:setup
          \      \       |         |          /
           +-----> :core:designsystem   :core:state
                         \                 /
                          +--> :core:domain <--+
                                 ^       ^
                          :core:data   :core:system
```

## Module Responsibilities & File Map

- `:core:domain` (`org.jetbrains.kotlin.jvm`): Pure Kotlin business rules with zero Android/Compose dependencies.
  - `Models`: Immutable domain types (`AppEntry`, `DockFolder`, `DockItem`, `LauncherPrefs`, `AppUsage`, `SystemSnapshot`, `UpdateCheckState`).
  - Engines: `SearchEngine`, `SpotlightEvaluator`, `CommandMatcher`, `FinderEngine`, `UpdateChecker`.
  - Contracts: `Gateways` (`PrefsGateway`, `UsageStatsGateway`, `CatalogGateway`, `SystemGateway`, `FileGateway`, `UpdateGateway`).
- `:core:system` (`com.android.library`): Focused Android platform bridges behind `SystemBridge`:
  - `UsageStatsBridge`, `AirBridgeProbe`, `HardwareActionsBridge`, `SystemTelemetryHelpers`, `SystemBridge`.
- `:core:data` (`com.android.library`, depends only on `:core:domain`):
  - `PrefsRepository`, `LauncherCatalogRepository`, `AppLaunchActions`, `AppIconCache`, `FileRepository`, `GitHubUpdateRepository`.
- `:core:designsystem` (`com.android.library` + Compose):
  - Theme: `GlassTokens`, `AdaptiveGlassPalette`, `GlassModifiers`, `KansoHaptics`.
  - Components: `GlassChrome`, `GlassIcons`, `DockAnchorIcons`, `GlassScrubbers`, `GlassSheets`, `AppIconResolver`.
- `:core:state` (`com.android.library`):
  - Contract: `LauncherUiState` (`LauncherOverlay`, `UiEffect`, `LauncherUiState`).
  - Orchestration: `LauncherStore`, `SpotlightProjection`, `FinderCoordinator`, `DockFolderCoordinator`, `AppAndCommandCoordinator`.
- `:feature:*` (`com.android.library` + Compose, depend only on `:core:domain`, `:core:designsystem`, `:core:state`):
  - `:feature:home`: `HomeScreen`, `MacMenuBar`, `MacCurvedDock`, `CurvedDockLens`, `CurvedDockChrome`, `CurvedDockRollerItem`, `CurvedDockEffects`.
  - `:feature:spotlight`: `SearchScreen`, `SpotlightHeaderAndInput`, `SpotlightResultsGrid`, `SpotlightCards`, `SpotlightAppGrid`, `SpotlightEffects`.
  - `:feature:finder`: `FinderScreen`, `FinderToolbar`, `FinderSidebar`, `FinderBrowserViews`, `FileActionsSheet`.
  - `:feature:settings`: `SettingsSheet`, `SettingsAppearanceAndDockSections`, `SettingsSearchAndSystemSections`, `UpdatesSection`, `DockManagerSheet`, `DockManagerTabs`, `DockFolderManagerRow`, `DockManagerAppRow`, `AppActionsSheet`, `FolderActionsSheet`.
  - `:feature:setup`: `SetupScreen`, `SetupSteps`, `SetupComponents`.
- `:app`: Composition root wiring gateways (`KansoApp`), Activity host (`MainActivity`, `KansoHost`, `KansoOverlayModals`), and `LauncherViewModel`.

## Contributor Guidelines

- **Respect layer direction**: `:core:data` and `:feature:*` must never import `:core:system`, and `:feature:*` must never import `:core:data`.
- **Keep files focused**: Split UI sections, gestures/effects, and domain coordinators before any file grows past ~480 lines.
- **Test pure rules fast**: Business logic and state transitions live in `:core:domain` and `:core:state` unit tests alongside integration tests in `:app`.
