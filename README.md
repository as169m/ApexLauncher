# Apex Launcher – Developer Edition

A native, offline-first Android home screen launcher built with Kotlin, Jetpack Compose, Material Design 3, Room SQLite, Jetpack DataStore, and real Android launcher APIs (`LauncherApps`, `RoleManager`, `AppWidgetHost`, `WallpaperManager`, `NotificationListenerService`, `UsageStatsManager`).

## Highlights

- **Real Default Home Replacement**: Registered with `ACTION_MAIN`, `CATEGORY_HOME`, and `CATEGORY_DEFAULT` plus `RoleManager.ROLE_HOME` onboarding.
- **8 Switchable Launcher Modes**: Linux Terminal, VS Code Workspace, Cyberpunk HUD, Matrix Terminal, Minimal Developer, Professional Workstation, Classic Grid, and Cybersecurity Operations Center (SOC).
- **Allowlisted Terminal Command Engine**: Tab autocomplete, quoted argument parsing, command history, aliases, macros, app launch/info/hide/favorite/uninstall, real system telemetry, settings intents, productivity commands, and theme switching.
- **VS Code-Style Command Palette**: Fuzzy search across apps, commands, settings, notes, tasks, projects, bookmarks, and macros.
- **20 Built-in Developer Themes + Theme Designer Studio**: Live HEX/RGB editor with validated JSON import/export.
- **Wallpaper Studio & Animated Canvas Engine**: 10 lifecycle-aware Canvas animations (Matrix rain, falling code, circuits, starfield, radar, CRT scanlines, etc.), Photo Picker support, and an optional system `WallpaperService`.
- **Developer Suite**: Project Dashboard, offline Developer Toolbox (Base64, URL, JSON, UUID, Timestamps, HEX/RGB, Binary, Regex, Text Diff/Case, Secure Password Generator, SHA-256/512, HMAC, Unverified JWT Decoder, Reference Cheatsheets), OkHttp API Client, and Network Diagnostics.
- **Privacy & Security**: Offline-first Room persistence, Android Keystore AES-GCM encryption for API environment secrets, PBKDF2 + AES-GCM encrypted JSON/ZIP backups via Storage Access Framework, and zero broad storage permissions.

## Manufacturer & Android API Notes

- **Xiaomi HyperOS / MIUI, Oppo ColorOS, Vivo, Realme**: Some OEMs require setting the default Home app via *Settings -> Apps -> Default Apps -> Home app* if `RoleManager` is suppressed.
- **Samsung One UI / Pixel / OnePlus**: Third-party widget binding and `RoleManager.ROLE_HOME` work seamlessly; per-core CPU frequency and `/proc/stat` telemetry are restricted by Android SELinux and therefore explicitly marked as restricted rather than fabricated.

## Build Instructions

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
