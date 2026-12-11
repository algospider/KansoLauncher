# Changelog

All notable changes to **Kanso Launcher** follow [Semantic Versioning](https://semver.org/).

## [2.0.0] - 2026-12-12

### Added
- Hardware live cross-window wallpaper blur (`Window.setBackgroundBlurRadius`) with directional 45-degree specular glass borders (`GlassTheme`).
- Modular layered architecture across `data/`, `system/`, and `ui/{theme,components,home,search}/`.
- Persistent **Smart | A-Z | Recent** search sorting backed by on-device launch telemetry (`PrefsStore`).
- Built-in inline math expression parser and `>files`, `>sync`, `>wifi`, `>bt`, `>display`, `>storage`, `>kanso` commands.
- Long-press `Move Up` / `Move Down` home favorite reordering and `AirBridge` live socket status pill.
- GitHub Actions CI & automated tagged APK releases (`v*.*.*`).
