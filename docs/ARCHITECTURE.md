# Apex Launcher – Developer Edition: System Architecture & Engineering Blueprint

## 1. Complete System Architecture

```text
+---------------------------------------------------------------------------------+
|                         PRESENTATION LAYER (Jetpack Compose)                    |
|  HomeContainer (8 Modes) | AppDrawer | CommandPalette | DevTools | Settings     |
|  Onboarding | ThemeStudio | WallpaperStudio | Productivity | SystemMonitor      |
+---------------------------------------+-----------------------------------------+
                                        | StateFlow<UiState> / Actions
+---------------------------------------v-----------------------------------------+
|                           VIEWMODEL & ENGINE LAYER                              |
|  LauncherViewModel | TerminalCommandEngine | CommandPaletteSearchEngine         |
|  ThemeRegistry (20+ Themes) | AnimatedWallpaperEngine | GestureRouter           |
+--------------------+------------------+--------------------+--------------------+
                     |                  |                    |
+--------------------v---+  +-----------v--------+  +--------v--------------------+
|   ANDROID SYSTEM APIs  |  |  LOCAL STORAGE     |  |  SECURITY & DIAGNOSTICS     |
|  LauncherApps / PM     |  |  Room SQLite DB    |  |  Android Keystore AES-GCM   |
|  RoleManager.ROLE_HOME |  |  Jetpack DataStore |  |  SAF Encrypted JSON/ZIP     |
|  AppWidgetHost/Manager |  |  Icon Bitmap Cache |  |  OkHttp TLS API Client      |
|  WallpaperManager      |  |                    |  |  SystemMonitorRepository    |
|  UsageStatsManager     |  +--------------------+  +-----------------------------+
|  NotificationListener  |
+------------------------+
```

## 2. Module & Package Dependency Diagram

```text
MainActivity / ApexApplication
  └── di/ApexContainer
        ├── ui/screens/* + ui/viewmodel/LauncherViewModel
        ├── engine/
        │     ├── theme/ThemeRegistry
        │     ├── terminal/TerminalCommandEngine
        │     ├── search/CommandPaletteSearchEngine
        │     └── animation/AnimatedWallpaperCanvas
        ├── core/
        │     ├── launcher/{AppDiscoveryRepository, DefaultLauncherManager}
        │     ├── database/ApexDatabase (Room + DAOs)
        │     ├── datastore/LauncherPreferencesRepository
        │     ├── systeminfo/SystemMonitorRepository
        │     ├── widgets/ApexWidgetHostManager
        │     ├── security/ApexCryptoManager
        │     ├── backup/BackupRestoreManager
        │     └── model/*
        └── services/{ApexNotificationListenerService, ApexLiveWallpaperService}
```

## 3. Database ER Diagram (Room SQLite)

```text
[workspaces] (id PK, name, mode, themeId, wallpaperId, dockStyle, active)
   └── 1:N [home_items] (id PK, workspaceId FK, page, row, col, type, packageName, folderName)
   └── 1:N [widget_instances] (appWidgetId PK, workspaceId FK, providerName, spanX, spanY)

[app_overrides] (packageName PK, customLabel, customCategory, isFavorite, isHidden, isPrivate, launchCount)
[custom_themes] (id PK, name, jsonPayload, createdAt)
[notes] (id PK, title, content, isMarkdown, isCodeSnippet, isPinned, isPrivate, tags, updatedAt)
[tasks] (id PK, title, priority, dueDate, projectId, isCompleted, recurringRule, createdAt)
[projects] (id PK, name, description, stack, repoUrl, prodUrl, devUrl, docsUrl, hostingUrl, status, deadline)
[bookmarks] (id PK, title, url, category, createdAt)
[terminal_history] (id PK, command, outputSummary, timestamp)
[aliases] (alias PK, targetCommand)
[macros] (id PK, name, commandTrigger, actionsJson, enabled, requireConfirm, lastRunAt)
[api_history] (id PK, method, url, statusCode, latencyMs, requestJson, responseSnippet, timestamp)
[focus_sessions] (id PK, durationMinutes, completed, startedAt)
[diagnostic_logs] (id PK, level, tag, message, timestamp)
```

## 4. Launcher Lifecycle Diagram

```text
System Boot / Home Key
       │
       ▼
MainActivity.onCreate() / onNewIntent(ACTION_MAIN + CATEGORY_HOME)
       │
       ├── Register PackageChangeReceiver (ADDED/REMOVED/REPLACED)
       ├── AppWidgetHost.startListening()
       ├── Resume SystemMonitor ticker (adaptive interval)
       ├── Resume AnimatedWallpaperCanvas (if !batterySaver && visible)
       ▼
onResume() -> Active Home Mode (1 of 8) -> Launch External App / Open Overlay
       │
       ▼
onPause() / onStop()
       ├── Pause AnimatedWallpaperCanvas immediately (0% idle GPU)
       ├── Pause SystemMonitor ticker
       └── AppWidgetHost.stopListening() onDestroy
```

## 5. Application Discovery Workflow

1. Query `LauncherApps.getActivityList(null, userHandle)` across available profiles (`UserManager.userProfiles`), falling back to `PackageManager.queryIntentActivities(MAIN/LAUNCHER)` if needed.
2. Merge authoritative Android package metadata (`packageName`, `label`, `versionName`, `firstInstallTime`, `lastUpdateTime`, `isSystemApp`) with Room `app_overrides` (favorites, hidden, custom labels, manual category overrides).
3. Run deterministic rule-based categorizer (20 categories) only when no manual category override exists.
4. Decode & cache `ImageBitmap` icons asynchronously on `Dispatchers.IO` into an LRU memory cache (`LruCache`) to guarantee zero UI jank during scrolling.
5. Listen for `ACTION_PACKAGE_ADDED`, `ACTION_PACKAGE_REMOVED`, and `ACTION_PACKAGE_CHANGED` to refresh incrementally.

## 6. Terminal Command Execution Workflow

`Input String` -> `Quoted Tokenizer` -> `Alias & Macro Expander` -> `Allowlisted CommandRegistry Lookup` -> `Argument Validator` -> `Suspend Command Handler` (Apps / System / Navigation / Productivity / Theme / Toolbox / Notifications) -> `Styled TerminalLine Output` + `Room History Log`. Arbitrary shell execution is explicitly prohibited.

## 7. Theme Engine Architecture

- `ApexThemeConfig` defines 12 semantic color tokens + typography family + corner radius + panel opacity + prompt style + default animation.
- `ThemeRegistry` provides 20 curated built-in themes + unlimited custom Room-persisted themes.
- JSON Import/Export strictly parses primitive hex color fields and enum identifiers (`org.json.JSONObject`) with schema validation—zero dynamic code execution.

## 8. Widget Hosting Architecture

- `ApexWidgetHostManager` encapsulates `AppWidgetHost(context, HOST_ID)` and `AppWidgetManager`.
- Native `AppWidgetHostView` instances are mounted inside Compose via `AndroidView` with proper `updateAppWidgetSize()` bounds.
- Binding uses `AppWidgetManager.bindAppWidgetIdIfAllowed()` and falls back to `ACTION_APPWIDGET_BIND` activity result + optional provider `configure` activity.

## 9. Home Screen Layout Data Model

Each `WorkspaceProfile` owns an independent `LauncherMode`, `ApexThemeConfig`, `WallpaperConfig`, `DockConfig`, grid dimensions (`rows x cols`), `HomeItemEntity` list (apps, folders, built-in system widgets), and `WidgetInstanceEntity` list (third-party Android widgets).

## 10. Gesture Recognition State Machine

`Idle` -> `PointerDown` -> `SwipeVertical` (Up: App Drawer / Down: Command Palette) | `SwipeHorizontal` (Left/Right: Switch Workspace or Home Page) | `DoubleTap` (Configurable action / Standby) | `LongPress` (Home Layout Editor). Edge zones (< 24dp from screen edges) are reserved for Android system navigation gestures.

## 11. Screen Navigation Map

- `splash` -> `onboarding` (first launch, skippable) -> `home` (8 modes + Command Palette overlay + Standby screen)
- `home` <-> `app_drawer` | `developer_dashboard` | `developer_toolbox` | `api_client` | `network_utils` | `system_monitor` | `widgets_hub` | `notifications_center` | `usage_stats` | `focus_mode` | `productivity_hub` (Notes / Tasks / Calendar / Timers / Bookmarks) | `macros_editor` | `theme_studio` | `wallpaper_studio` | `workspace_manager` | `home_editor` | `settings_hub` (Gestures / Dock / Icons / Identity / Privacy / Backup / Permissions / Performance / Diagnostics / About)

## 12. Android Permission Matrix

| Capability | Permission / Access | Type | Fallback When Denied |
|---|---|---|---|
| Launchable Apps | `<queries>` `MAIN/LAUNCHER` | Manifest Query | Core launcher works without `QUERY_ALL_PACKAGES` |
| Gallery Wallpaper / Avatar | Zero-permission `PickVisualMedia` | System Photo Picker | Built-in wallpapers & procedural gradients |
| Backup Export / Import | Zero-permission SAF (`CreateDocument`/`OpenDocument`) | System Picker | Local in-app Room persistence remains active |
| System Wallpaper Set | `SET_WALLPAPER` | Install-time Normal | In-launcher background still works |
| API Client & Net Diag | `INTERNET`, `ACCESS_NETWORK_STATE` | Install-time Normal | Offline toolbox & launcher unaffected |
| App Uninstall Dialog | `REQUEST_DELETE_PACKAGES` | Install-time Normal | Opens App Info screen |
| Notification Summaries | `BIND_NOTIFICATION_LISTENER_SERVICE` | Special Access | Shows authorization guide card |
| Usage Analytics | `PACKAGE_USAGE_STATS` | Special Access | Displays clear "Grant Usage Access" state |

## 13. Android Version Compatibility Matrix

- **API 24–28**: Graceful compatibility fallback for `RoleManager` (uses `ACTION_HOME_SETTINGS`), `PowerManager.currentThermalStatus` (shows `Unsupported on API < 29`).
- **API 29+ (Android 10+)**: Full `RoleManager.ROLE_HOME` request dialog, thermal status reporting, dark mode & gesture nav insets.
- **API 31+ (Android 12+)**: Adaptive dynamic theming option, enhanced `AppWidgetProviderInfo` sizing.
- **API 33–36 (Android 13–16)**: Photo Picker native integration, predictive edge-to-edge `WindowInsets`.

## 14. Performance Optimization Strategy

1. Zero network requests during startup or home rendering.
2. Async `LruCache` bitmap icon loading on `Dispatchers.IO`.
3. Lifecycle-bound animations (`Lifecycle.State.RESUMED`) with automatic Battery Saver / Ultra AMOLED throttling.
4. Adaptive telemetry polling (2s when System Monitor is visible, 10s on HUD, paused in background).

## 15. Development Roadmap & Acceptance Criteria

- **Phase 1 (Core Launcher)**: Real `HOME` intent filter, `RoleManager`, live app discovery, app drawer, Room DB, DataStore. *Criteria*: Installs as selectable home screen and launches real apps.
- **Phase 2 (Developer Modes & Terminal)**: 8 distinct launcher modes, allowlisted terminal engine with history & autocomplete, global Command Palette. *Criteria*: Every command executes real state/system actions.
- **Phase 3 (Personalization)**: 20+ themes, Theme Designer with JSON export/import, Wallpaper Studio + 10 animated canvases + `WallpaperService`, Workspaces, Gestures, Dock, Icons. *Criteria*: Live instant switching with persistence.
- **Phase 4 (Widgets & Insights)**: Built-in widgets, real `AppWidgetHost`, System Monitor, Notification Center, Usage Dashboard, Focus Mode. *Criteria*: Zero fabricated hardware metrics.
- **Phase 5 (Developer Productivity & Security)**: Toolbox, OkHttp API Client, Network Diagnostics, Notes/Tasks/Calendar/Timers/Bookmarks, Macros, Keystore encryption, Encrypted JSON/ZIP Backup. *Criteria*: Offline-first, encrypted secrets, passing JVM tests & clean APK build.
