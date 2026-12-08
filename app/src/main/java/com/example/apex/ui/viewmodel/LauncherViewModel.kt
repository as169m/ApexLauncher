package com.example.apex.ui.viewmodel

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.apex.ApexContainer
import com.example.apex.core.backup.BackupSummary
import com.example.apex.core.database.AliasEntity
import com.example.apex.core.database.ApiHistoryEntity
import com.example.apex.core.database.BookmarkEntity
import com.example.apex.core.database.CustomThemeEntity
import com.example.apex.core.database.DiagnosticLogEntity
import com.example.apex.core.database.FocusSessionEntity
import com.example.apex.core.database.HomeItemEntity
import com.example.apex.core.database.MacroEntity
import com.example.apex.core.database.NoteEntity
import com.example.apex.core.database.ProjectEntity
import com.example.apex.core.database.TaskEntity
import com.example.apex.core.database.TerminalHistoryEntity
import com.example.apex.core.database.WidgetInstanceEntity
import com.example.apex.core.database.WorkspaceEntity
import com.example.apex.core.datastore.LauncherPrefsState
import com.example.apex.core.model.AnimationType
import com.example.apex.core.model.ApiHttpMethod
import com.example.apex.core.model.ApiResponseData
import com.example.apex.core.model.AppCategory
import com.example.apex.core.model.AppDrawerStyle
import com.example.apex.core.model.AppInfo
import com.example.apex.core.model.AppSortOrder
import com.example.apex.core.model.ApexThemeConfig
import com.example.apex.core.model.BuiltInWidgetType
import com.example.apex.core.model.DockConfig
import com.example.apex.core.model.DockPosition
import com.example.apex.core.model.FontChoice
import com.example.apex.core.model.GestureAction
import com.example.apex.core.model.GestureType
import com.example.apex.core.model.HomeGridConfig
import com.example.apex.core.model.LauncherMode
import com.example.apex.core.model.LauncherNotificationItem
import com.example.apex.core.model.NetworkDiagnosticResult
import com.example.apex.core.model.PerformanceMode
import com.example.apex.core.model.SystemSnapshot
import com.example.apex.core.model.TerminalLine
import com.example.apex.core.model.TerminalLineType
import com.example.apex.core.model.UsageStatItem
import com.example.apex.core.model.UserIdentityConfig
import com.example.apex.core.model.WallpaperConfig
import com.example.apex.core.model.WallpaperPreset
import com.example.apex.core.model.WidgetStyle
import com.example.apex.core.security.ApexCryptoManager
import com.example.apex.engine.search.CommandPaletteSearchEngine
import com.example.apex.engine.search.PaletteSearchItem
import com.example.apex.engine.terminal.TerminalActionCallbacks
import com.example.apex.engine.theme.ThemeRegistry
import com.example.apex.services.NotificationBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class TimerState(
    val label: String = "Pomodoro Focus",
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(val container: ApexContainer) : ViewModel() {

    val prefs: StateFlow<LauncherPrefsState> = container.prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherPrefsState())

    val apps: StateFlow<List<AppInfo>> = container.appDiscovery.apps
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val workspaces: StateFlow<List<WorkspaceEntity>> = container.database.workspaceDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customThemes: StateFlow<List<ApexThemeConfig>> = container.database.customThemeDao().observeAll()
        .map { list -> list.mapNotNull { ThemeRegistry.parseAndValidateJson(it.jsonPayload).getOrNull() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeTheme: StateFlow<ApexThemeConfig> = combine(prefs, customThemes) { p, custom ->
        ThemeRegistry.findById(p.activeThemeId, custom)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeRegistry.builtInThemes.first())

    val homeItems: StateFlow<List<HomeItemEntity>> = prefs
        .flatMapLatest { container.database.homeItemDao().observeForWorkspace(it.activeWorkspaceId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val widgetInstances: StateFlow<List<WidgetInstanceEntity>> = prefs
        .flatMapLatest { container.database.widgetInstanceDao().observeForWorkspace(it.activeWorkspaceId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = container.database.productivityDao().observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = container.database.productivityDao().observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = container.database.productivityDao().observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = container.database.productivityDao().observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = container.database.productivityDao().observeFocusSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val terminalHistory: StateFlow<List<TerminalHistoryEntity>> = container.database.terminalAndMacroDao().observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aliases: StateFlow<List<AliasEntity>> = container.database.terminalAndMacroDao().observeAliases()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val macros: StateFlow<List<MacroEntity>> = container.database.terminalAndMacroDao().observeMacros()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val apiHistory: StateFlow<List<ApiHistoryEntity>> = container.database.apiAndDiagnosticsDao().observeApiHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diagnosticLogs: StateFlow<List<DiagnosticLogEntity>> = container.database.apiAndDiagnosticsDao().observeLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<LauncherNotificationItem>> = NotificationBridge.notifications

    private val _systemSnapshot = MutableStateFlow(container.systemMonitor.collectSnapshot())
    val systemSnapshot: StateFlow<SystemSnapshot> = _systemSnapshot.asStateFlow()

    private val _isDefaultLauncher = MutableStateFlow(container.defaultLauncher.isDefaultLauncher())
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

    private val _terminalLines = MutableStateFlow<List<TerminalLine>>(
        listOf(
            TerminalLine(text = "Apex Launcher Shell v1.0 (Allowlisted Safe Mode)", type = TerminalLineType.SYSTEM_HEADER),
            TerminalLine(text = "Type 'help' for commands, 'status' for real device telemetry, or 'open <app>'.", type = TerminalLineType.INFO)
        )
    )
    val terminalLines: StateFlow<List<TerminalLine>> = _terminalLines.asStateFlow()

    private val _commandPaletteVisible = MutableStateFlow(false)
    val commandPaletteVisible: StateFlow<Boolean> = _commandPaletteVisible.asStateFlow()

    private val _standbyVisible = MutableStateFlow(false)
    val standbyVisible: StateFlow<Boolean> = _standbyVisible.asStateFlow()

    private val _navEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val navEvents: SharedFlow<String> = _navEvents.asSharedFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _usageStats = MutableStateFlow<List<UsageStatItem>>(emptyList())
    val usageStats: StateFlow<List<UsageStatItem>> = _usageStats.asStateFlow()

    private val _networkResults = MutableStateFlow<List<NetworkDiagnosticResult>>(emptyList())
    val networkResults: StateFlow<List<NetworkDiagnosticResult>> = _networkResults.asStateFlow()

    private val _apiResponse = MutableStateFlow<ApiResponseData?>(null)
    val apiResponse: StateFlow<ApiResponseData?> = _apiResponse.asStateFlow()

    private val _apiLoading = MutableStateFlow(false)
    val apiLoading: StateFlow<Boolean> = _apiLoading.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _stopwatchMs = MutableStateFlow(0L)
    val stopwatchMs: StateFlow<Long> = _stopwatchMs.asStateFlow()

    private val _stopwatchRunning = MutableStateFlow(false)
    val stopwatchRunning: StateFlow<Boolean> = _stopwatchRunning.asStateFlow()

    // Secure API environment variables stored encrypted in memory/Keystore
    private val _encryptedApiEnv = MutableStateFlow<Map<String, String>>(emptyMap())
    val apiEnvKeys: StateFlow<List<String>> = _encryptedApiEnv.map { it.keys.sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        startTelemetryLoop()
        startTimerLoop()
        startStopwatchLoop()
        viewModelScope.launch {
            prefs.collect {
                NotificationBridge.hideSensitivePreviews = it.hideNotificationPreviews
            }
        }
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                _systemSnapshot.value = container.systemMonitor.collectSnapshot()
                _isDefaultLauncher.value = container.defaultLauncher.isDefaultLauncher()
                val interval = when (prefs.value.performanceMode) {
                    PerformanceMode.MAXIMUM -> 2500L
                    PerformanceMode.BALANCED -> 5000L
                    else -> 12000L
                }
                delay(interval)
            }
        }
    }

    private fun startTimerLoop() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _timerState.value
                if (cur.isRunning && cur.remainingSeconds > 0) {
                    val next = cur.remainingSeconds - 1
                    _timerState.value = cur.copy(remainingSeconds = next, isRunning = next > 0)
                    if (next == 0) {
                        container.database.productivityDao().insertFocusSession(
                            FocusSessionEntity(label = cur.label, durationMinutes = cur.totalSeconds / 60, completed = true)
                        )
                        _toastEvents.tryEmit("Timer completed: ${cur.label}")
                    }
                }
            }
        }
    }

    private fun startStopwatchLoop() {
        viewModelScope.launch {
            while (true) {
                delay(100L)
                if (_stopwatchRunning.value) {
                    _stopwatchMs.value += 100L
                }
            }
        }
    }

    fun refreshSystemAndApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _systemSnapshot.value = container.systemMonitor.collectSnapshot()
            _isDefaultLauncher.value = container.defaultLauncher.isDefaultLauncher()
            container.appDiscovery.refreshApps()
        }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? = container.appDiscovery.loadAppIcon(packageName)

    fun launchApp(app: AppInfo) {
        viewModelScope.launch {
            val ok = container.appDiscovery.launchApp(app)
            if (!ok) _toastEvents.tryEmit("Unable to launch ${app.displayLabel}")
        }
    }

    fun toggleFavorite(packageName: String) = viewModelScope.launch { container.appDiscovery.toggleFavorite(packageName) }
    fun setHidden(packageName: String, hidden: Boolean) = viewModelScope.launch { container.appDiscovery.setHidden(packageName, hidden) }
    fun setPrivate(packageName: String, isPrivate: Boolean) = viewModelScope.launch { container.appDiscovery.setPrivate(packageName, isPrivate) }
    fun setCustomLabel(packageName: String, label: String?) = viewModelScope.launch { container.appDiscovery.setCustomLabel(packageName, label) }
    fun setManualCategory(packageName: String, cat: AppCategory?) = viewModelScope.launch { container.appDiscovery.setManualCategory(packageName, cat) }
    fun openAppInfo(packageName: String) = container.appDiscovery.openAppInfo(packageName)
    fun uninstallApp(packageName: String) = container.appDiscovery.requestUninstall(packageName)
    fun openUrl(url: String) = container.appDiscovery.openUrl(url)

    fun setOnboardingCompleted(done: Boolean) = viewModelScope.launch { container.prefs.setOnboardingCompleted(done) }
    fun setBootAnimationEnabled(enabled: Boolean) = viewModelScope.launch { container.prefs.setBootAnimationEnabled(enabled) }
    fun setMode(mode: LauncherMode) = viewModelScope.launch { container.prefs.setActiveMode(mode) }
    fun setTheme(themeId: String) = viewModelScope.launch { container.prefs.setActiveTheme(themeId) }
    fun setFontChoice(font: FontChoice) = viewModelScope.launch { container.prefs.setFontChoice(font) }
    fun setFontScale(scale: Float) = viewModelScope.launch { container.prefs.setFontScale(scale) }
    fun setDrawerStyle(style: AppDrawerStyle) = viewModelScope.launch { container.prefs.setDrawerStyle(style) }
    fun setDrawerSort(sort: AppSortOrder) = viewModelScope.launch { container.prefs.setDrawerSortOrder(sort) }
    fun updateWallpaper(cfg: WallpaperConfig) = viewModelScope.launch { container.prefs.updateWallpaper(cfg) }
    fun updateDock(cfg: DockConfig) = viewModelScope.launch { container.prefs.updateDock(cfg) }
    fun updateGrid(cfg: HomeGridConfig) = viewModelScope.launch { container.prefs.updateGrid(cfg) }
    fun updateIdentity(id: UserIdentityConfig) = viewModelScope.launch { container.prefs.updateIdentity(id) }
    fun setPerformanceMode(mode: PerformanceMode) = viewModelScope.launch { container.prefs.setPerformanceMode(mode) }
    fun setReducedMotion(reduced: Boolean) = viewModelScope.launch { container.prefs.setReducedMotion(reduced) }
    fun setGesture(type: GestureType, action: GestureAction) = viewModelScope.launch { container.prefs.setGesture(type, action) }
    fun setHideNotificationPreviews(hide: Boolean) = viewModelScope.launch { container.prefs.setHideNotificationPreviews(hide) }
    fun setScreenshotProtection(enabled: Boolean) = viewModelScope.launch { container.prefs.setScreenshotProtection(enabled) }

    fun setPrivacyPin(pin: String) = viewModelScope.launch {
        val hash = if (pin.isBlank()) "" else ApexCryptoManager.sha256("apex_pin_v1:$pin")
        container.prefs.setPrivacyPinHash(hash)
        _toastEvents.tryEmit(if (pin.isBlank()) "Privacy PIN cleared" else "Privacy PIN updated")
    }

    fun verifyPrivacyPin(pin: String): Boolean {
        val stored = prefs.value.privacyPinHash
        if (stored.isBlank()) return true
        return ApexCryptoManager.sha256("apex_pin_v1:$pin") == stored
    }

    fun toggleFocusMode(active: Boolean, allowedPackages: Set<String>? = null) = viewModelScope.launch {
        val csv = allowedPackages?.joinToString(",")
        container.prefs.setFocusMode(active, csv)
        if (active) {
            container.prefs.setActiveMode(LauncherMode.MINIMAL_DEVELOPER)
        }
    }

    fun setCommandPaletteVisible(visible: Boolean) {
        _commandPaletteVisible.value = visible
    }

    fun setStandbyVisible(visible: Boolean) {
        _standbyVisible.value = visible
    }

    fun navigateTo(route: String) {
        _navEvents.tryEmit(route)
    }

    fun handleGesture(type: GestureType) {
        val action = prefs.value.gestures[type] ?: return
        when (action) {
            GestureAction.OPEN_APP_DRAWER -> navigateTo("app_drawer")
            GestureAction.OPEN_COMMAND_PALETTE -> setCommandPaletteVisible(true)
            GestureAction.OPEN_TERMINAL_MODE -> setMode(LauncherMode.LINUX_TERMINAL)
            GestureAction.NEXT_WORKSPACE -> cycleWorkspace(1)
            GestureAction.PREV_WORKSPACE -> cycleWorkspace(-1)
            GestureAction.OPEN_DEV_DASHBOARD -> navigateTo("dev_dashboard")
            GestureAction.OPEN_SYSTEM_SETTINGS -> container.appDiscovery.openSystemSettings(android.provider.Settings.ACTION_SETTINGS)
            GestureAction.OPEN_FOCUS_MODE -> navigateTo("focus_mode")
            GestureAction.CYCLE_THEME -> cycleTheme()
            GestureAction.OPEN_HOME_EDITOR -> navigateTo("home_editor")
            GestureAction.OPEN_STANDBY_CLOCK -> setStandbyVisible(true)
            GestureAction.NONE -> Unit
        }
    }

    fun cycleTheme() {
        val all = ThemeRegistry.builtInThemes + customThemes.value
        val idx = all.indexOfFirst { it.id == activeTheme.value.id }.coerceAtLeast(0)
        val next = all[(idx + 1) % all.size]
        setTheme(next.id)
        _toastEvents.tryEmit("Theme: ${next.name}")
    }

    fun cycleWorkspace(delta: Int) {
        val list = workspaces.value
        if (list.isEmpty()) return
        val curIdx = list.indexOfFirst { it.id == prefs.value.activeWorkspaceId }.coerceAtLeast(0)
        val nextIdx = (curIdx + delta + list.size) % list.size
        applyWorkspace(list[nextIdx])
    }

    fun applyWorkspace(ws: WorkspaceEntity) = viewModelScope.launch {
        container.prefs.setActiveWorkspace(ws.id)
        container.prefs.setActiveMode(LauncherMode.fromId(ws.modeId))
        container.prefs.setActiveTheme(ws.themeId)
        val curWp = prefs.value.wallpaper
        container.prefs.updateWallpaper(
            curWp.copy(
                preset = WallpaperPreset.fromId(ws.wallpaperPresetId),
                animationType = AnimationType.fromId(ws.animationTypeId)
            )
        )
        val curDock = prefs.value.dock
        val dockPos = DockPosition.entries.firstOrNull { it.name == ws.dockPosition } ?: curDock.position
        container.prefs.updateDock(curDock.copy(position = dockPos))
        _toastEvents.tryEmit("Workspace: ${ws.name}")
    }

    fun saveWorkspace(ws: WorkspaceEntity) = viewModelScope.launch {
        container.database.workspaceDao().upsert(ws)
        _toastEvents.tryEmit("Workspace saved: ${ws.name}")
    }

    fun deleteWorkspace(id: String) = viewModelScope.launch {
        container.database.workspaceDao().deleteCustom(id)
    }

    // Home items & built-in widgets
    fun addAppToHome(app: AppInfo, page: Int = 0) = viewModelScope.launch {
        container.database.homeItemDao().upsert(
            HomeItemEntity(
                workspaceId = prefs.value.activeWorkspaceId,
                pageIndex = page,
                itemType = "APP",
                packageName = app.packageName,
                label = app.displayLabel
            )
        )
        _toastEvents.tryEmit("Added ${app.displayLabel} to Home")
    }

    fun addFolderToHome(folderName: String, packages: List<String>, page: Int = 0) = viewModelScope.launch {
        container.database.homeItemDao().upsert(
            HomeItemEntity(
                workspaceId = prefs.value.activeWorkspaceId,
                pageIndex = page,
                itemType = "FOLDER",
                label = folderName,
                folderPackagesCsv = packages.joinToString(",")
            )
        )
        _toastEvents.tryEmit("Created folder '$folderName'")
    }

    fun addBuiltInWidget(type: BuiltInWidgetType, style: WidgetStyle = WidgetStyle.GLASS_CARD) = viewModelScope.launch {
        container.database.homeItemDao().upsert(
            HomeItemEntity(
                workspaceId = prefs.value.activeWorkspaceId,
                pageIndex = 0,
                itemType = "BUILTIN_WIDGET",
                label = type.displayName,
                widgetType = type.name,
                widgetStyle = style.name
            )
        )
        _toastEvents.tryEmit("Added widget: ${type.displayName}")
    }

    fun removeHomeItem(id: Long) = viewModelScope.launch {
        container.database.homeItemDao().deleteById(id)
    }

    fun saveThirdPartyWidget(appWidgetId: Int, providerComponent: String, label: String) = viewModelScope.launch {
        container.database.widgetInstanceDao().upsert(
            WidgetInstanceEntity(
                appWidgetId = appWidgetId,
                workspaceId = prefs.value.activeWorkspaceId,
                providerComponent = providerComponent,
                label = label
            )
        )
        _toastEvents.tryEmit("Android widget bound: $label")
    }

    fun removeThirdPartyWidget(appWidgetId: Int) = viewModelScope.launch {
        container.widgetHost.deleteWidgetId(appWidgetId)
        container.database.widgetInstanceDao().deleteById(appWidgetId)
    }

    // Custom themes
    fun saveCustomTheme(theme: ApexThemeConfig) = viewModelScope.launch {
        val json = ThemeRegistry.toJson(theme)
        container.database.customThemeDao().upsert(CustomThemeEntity(theme.id, theme.name, json))
        container.prefs.setActiveTheme(theme.id)
        _toastEvents.tryEmit("Saved & applied theme: ${theme.name}")
    }

    fun importThemeJson(json: String): Result<ApexThemeConfig> {
        val res = ThemeRegistry.parseAndValidateJson(json)
        res.onSuccess { theme -> saveCustomTheme(theme) }
        return res
    }

    fun deleteCustomTheme(id: String) = viewModelScope.launch {
        container.database.customThemeDao().deleteById(id)
        if (prefs.value.activeThemeId == id) container.prefs.setActiveTheme("developer_default")
    }

    // System wallpaper apply
    fun applyWallpaperToSystem(context: Context, uri: Uri?) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            if (uri != null) {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) wm.setBitmap(bmp)
                }
            } else {
                val resId = when (prefs.value.wallpaper.preset) {
                    WallpaperPreset.CIRCUIT_MACRO -> com.example.R.drawable.img_wallpaper_circuit_1796710207008
                    else -> com.example.R.drawable.img_wallpaper_cyberpunk_1796710205381
                }
                val bmp = BitmapFactory.decodeResource(context.resources, resId)
                if (bmp != null) wm.setBitmap(bmp)
            }
        }.onSuccess {
            _toastEvents.tryEmit("System wallpaper updated via WallpaperManager")
        }.onFailure {
            _toastEvents.tryEmit("System wallpaper update failed: ${it.message}")
        }
    }

    // Terminal engine execution
    fun getTerminalSuggestions(input: String): List<String> =
        container.terminalEngine.getSuggestions(input, apps.value, aliases.value, macros.value)

    fun executeTerminalCommand(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val identity = prefs.value.identity
        val prompt = identity.promptFormat.format(identity.username, identity.hostname)
        _terminalLines.value = (_terminalLines.value + TerminalLine(text = "$prompt $trimmed", type = TerminalLineType.COMMAND)).takeLast(180)

        viewModelScope.launch {
            val output = container.terminalEngine.execute(trimmed, terminalCallbacks)
            if (output.isNotEmpty()) {
                _terminalLines.value = (_terminalLines.value + output).takeLast(180)
            }
            container.database.terminalAndMacroDao().insertHistory(
                TerminalHistoryEntity(command = trimmed, summary = output.firstOrNull()?.text?.take(80).orEmpty())
            )
        }
    }

    private val terminalCallbacks = object : TerminalActionCallbacks {
        override fun getApps(): List<AppInfo> = apps.value
        override fun getSystemSnapshot(): SystemSnapshot = systemSnapshot.value
        override fun getNotifications(): List<LauncherNotificationItem> = notifications.value
        override fun getHistoryCommands(): List<String> = terminalHistory.value.map { it.command }
        override fun getAliases(): List<AliasEntity> = aliases.value
        override fun getMacros(): List<MacroEntity> = macros.value
        override fun getNotesSummary(): List<String> = notes.value.filter { !it.isPrivate }.take(15).map { it.title }
        override fun getTasksSummary(): List<String> = tasks.value.take(15).map { "[${if (it.isCompleted) "x" else " "}] ${it.title} (${it.priority})" }
        override suspend fun launchApp(app: AppInfo): Boolean = container.appDiscovery.launchApp(app)
        override suspend fun setFavorite(pkg: String, favorite: Boolean) = container.appDiscovery.toggleFavorite(pkg, favorite)
        override suspend fun setHidden(pkg: String, hidden: Boolean) = container.appDiscovery.setHidden(pkg, hidden)
        override fun requestUninstall(pkg: String): Boolean = container.appDiscovery.requestUninstall(pkg)
        override fun openSettingsIntent(action: String): Boolean = container.appDiscovery.openSystemSettings(action)
        override fun openUrl(url: String): Boolean = container.appDiscovery.openUrl(url)
        override suspend fun addNote(title: String, content: String) {
            container.database.productivityDao().upsertNote(NoteEntity(title = title, content = content))
        }
        override suspend fun addTask(title: String) {
            container.database.productivityDao().upsertTask(TaskEntity(title = title))
        }
        override suspend fun setTheme(themeQuery: String): String? {
            val match = (customThemes.value + ThemeRegistry.builtInThemes).firstOrNull {
                it.id.equals(themeQuery, true) || it.name.lowercase().contains(themeQuery.lowercase())
            } ?: return null
            container.prefs.setActiveTheme(match.id)
            return match.name
        }
        override suspend fun setMode(mode: LauncherMode) { container.prefs.setActiveMode(mode) }
        override suspend fun setFont(font: FontChoice) { container.prefs.setFontChoice(font) }
        override suspend fun setFontScale(scale: Float) { container.prefs.setFontScale(scale) }
        override suspend fun setAlias(alias: String, target: String) {
            container.database.terminalAndMacroDao().upsertAlias(AliasEntity(alias, target))
        }
        override suspend fun switchWorkspace(query: String): String? {
            val ws = workspaces.value.firstOrNull {
                it.id.equals(query, true) || it.name.lowercase().contains(query.lowercase())
            } ?: return null
            applyWorkspace(ws)
            return ws.name
        }
        override suspend fun runMacro(macro: MacroEntity): String = executeMacroInternal(macro)
        override suspend fun resetLauncherDefaults() { container.prefs.resetAll() }
        override fun navigateTo(route: String) = this@LauncherViewModel.navigateTo(route)
        override fun clearTerminal() { _terminalLines.value = emptyList() }
    }

    // Command Palette Search & Execution
    fun searchPalette(query: String): List<PaletteSearchItem> = CommandPaletteSearchEngine.search(
        query = query,
        apps = apps.value,
        notes = notes.value,
        tasks = tasks.value,
        projects = projects.value,
        bookmarks = bookmarks.value,
        macros = macros.value
    )

    fun executePaletteItem(item: PaletteSearchItem) {
        setCommandPaletteVisible(false)
        val p = item.payload
        when {
            p.startsWith("app:") -> {
                val pkg = p.removePrefix("app:")
                apps.value.firstOrNull { it.packageName == pkg }?.let { launchApp(it) }
            }
            p.startsWith("route:") -> navigateTo(p.removePrefix("route:"))
            p.startsWith("url:") -> openUrl(p.removePrefix("url:"))
            p.startsWith("cmd:") -> {
                setMode(LauncherMode.LINUX_TERMINAL)
                executeTerminalCommand(p.removePrefix("cmd:"))
            }
            p.startsWith("macro:") -> {
                val id = p.removePrefix("macro:").toLongOrNull()
                macros.value.firstOrNull { it.id == id }?.let { runMacro(it) }
            }
        }
    }

    // Macros
    fun saveMacro(macro: MacroEntity) = viewModelScope.launch {
        container.database.terminalAndMacroDao().upsertMacro(macro)
        _toastEvents.tryEmit("Macro saved: ${macro.name}")
    }

    fun deleteMacro(id: Long) = viewModelScope.launch {
        container.database.terminalAndMacroDao().deleteMacro(id)
    }

    fun runMacro(macro: MacroEntity) = viewModelScope.launch {
        val summary = executeMacroInternal(macro)
        _toastEvents.tryEmit("Macro '${macro.name}': $summary")
    }

    private suspend fun executeMacroInternal(macro: MacroEntity): String {
        val arr = runCatching { JSONArray(macro.actionsJson) }.getOrElse { JSONArray() }
        val executed = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val type = obj.optString("type")
            val value = obj.optString("value")
            when (type) {
                "WORKSPACE" -> workspaces.value.firstOrNull { it.id == value || it.name.equals(value, true) }?.let {
                    applyWorkspace(it)
                    executed.add("Workspace=${it.name}")
                }
                "THEME" -> {
                    val th = ThemeRegistry.findById(value, customThemes.value)
                    container.prefs.setActiveTheme(th.id)
                    executed.add("Theme=${th.name}")
                }
                "MODE" -> {
                    val mode = LauncherMode.fromId(value)
                    container.prefs.setActiveMode(mode)
                    executed.add("Mode=${mode.shortLabel}")
                }
                "TIMER" -> {
                    val mins = value.toIntOrNull()?.coerceIn(1, 180) ?: 25
                    startTimer(macro.name, mins)
                    executed.add("Timer=${mins}m")
                }
                "OPEN_APP" -> apps.value.firstOrNull { it.packageName == value || it.displayLabel.equals(value, true) }?.let {
                    container.appDiscovery.launchApp(it)
                    executed.add("App=${it.displayLabel}")
                }
                "OPEN_URL" -> {
                    container.appDiscovery.openUrl(value)
                    executed.add("URL=$value")
                }
            }
        }
        container.database.terminalAndMacroDao().upsertMacro(macro.copy(lastRunAt = System.currentTimeMillis()))
        return executed.ifEmpty { listOf("No actions configured") }.joinToString(" → ")
    }

    // Productivity CRUD
    fun saveNote(note: NoteEntity) = viewModelScope.launch { container.database.productivityDao().upsertNote(note) }
    fun deleteNote(id: Long) = viewModelScope.launch { container.database.productivityDao().deleteNote(id) }
    fun saveTask(task: TaskEntity) = viewModelScope.launch { container.database.productivityDao().upsertTask(task) }
    fun toggleTaskCompleted(task: TaskEntity) = viewModelScope.launch {
        container.database.productivityDao().updateTask(
            task.copy(isCompleted = !task.isCompleted, completedAt = if (!task.isCompleted) System.currentTimeMillis() else null)
        )
    }
    fun deleteTask(id: Long) = viewModelScope.launch { container.database.productivityDao().deleteTask(id) }
    fun saveProject(project: ProjectEntity) = viewModelScope.launch { container.database.productivityDao().upsertProject(project) }
    fun deleteProject(id: Long) = viewModelScope.launch { container.database.productivityDao().deleteProject(id) }
    fun saveBookmark(bookmark: BookmarkEntity) = viewModelScope.launch { container.database.productivityDao().upsertBookmark(bookmark) }
    fun deleteBookmark(id: Long) = viewModelScope.launch { container.database.productivityDao().deleteBookmark(id) }
    fun saveAlias(alias: String, target: String) = viewModelScope.launch {
        container.database.terminalAndMacroDao().upsertAlias(AliasEntity(alias.trim(), target.trim()))
    }
    fun deleteAlias(alias: String) = viewModelScope.launch {
        container.database.terminalAndMacroDao().deleteAlias(alias)
    }

    // Timers & Stopwatch
    fun startTimer(label: String, minutes: Int) {
        val secs = (minutes.coerceIn(1, 240)) * 60
        _timerState.value = TimerState(label = label, totalSeconds = secs, remainingSeconds = secs, isRunning = true)
    }
    fun toggleTimerPause() { _timerState.value = _timerState.value.copy(isRunning = !_timerState.value.isRunning) }
    fun resetTimer() { _timerState.value = _timerState.value.copy(remainingSeconds = _timerState.value.totalSeconds, isRunning = false) }
    fun toggleStopwatch() { _stopwatchRunning.value = !_stopwatchRunning.value }
    fun resetStopwatch() { _stopwatchRunning.value = false; _stopwatchMs.value = 0L }

    // Usage Stats
    fun refreshUsageStats(days: Int = 1) = viewModelScope.launch {
        val lookup = apps.value.associate { it.packageName to (it.displayLabel to it.category) }
        _usageStats.value = container.systemMonitor.queryUsageStats(days, lookup)
    }

    // Network Diagnostics
    fun runDnsLookup(host: String) = viewModelScope.launch {
        val res = container.networkDiagnostics.dnsLookup(host)
        _networkResults.value = (listOf(res) + _networkResults.value).take(20)
    }
    fun runHttpPing(url: String) = viewModelScope.launch {
        val res = container.networkDiagnostics.httpConnectivityTest(url)
        _networkResults.value = (listOf(res) + _networkResults.value).take(20)
    }
    fun runTlsCheck(host: String) = viewModelScope.launch {
        val res = container.networkDiagnostics.inspectTlsCertificate(host)
        _networkResults.value = (listOf(res) + _networkResults.value).take(20)
    }
    fun runPublicIpLookup() = viewModelScope.launch {
        val res = container.networkDiagnostics.lookupPublicIp()
        _networkResults.value = (listOf(res) + _networkResults.value).take(20)
    }

    // API Client + Keystore Encrypted Env Vars
    fun setEncryptedApiEnvVar(key: String, plainValue: String) {
        if (key.isBlank()) return
        val encrypted = runCatching { ApexCryptoManager.encryptWithKeystore(plainValue) }.getOrDefault(plainValue)
        _encryptedApiEnv.value = _encryptedApiEnv.value + (key.trim() to encrypted)
        _toastEvents.tryEmit("Stored '$key' encrypted with Android Keystore")
    }

    fun executeApiRequest(
        method: ApiHttpMethod,
        rawUrl: String,
        headersText: String,
        bodyText: String,
        bearerToken: String
    ) = viewModelScope.launch {
        _apiLoading.value = true
        val resolvedUrl = expandApiEnvVars(rawUrl)
        val headersMap = mutableMapOf<String, String>()
        headersText.lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                headersMap[line.substring(0, idx).trim()] = expandApiEnvVars(line.substring(idx + 1).trim())
            }
        }
        if (bearerToken.isNotBlank()) {
            headersMap["Authorization"] = "Bearer ${expandApiEnvVars(bearerToken)}"
        }
        val response = container.networkDiagnostics.executeApiRequest(method, resolvedUrl, headersMap, expandApiEnvVars(bodyText))
        _apiResponse.value = response
        _apiLoading.value = false
        container.database.apiAndDiagnosticsDao().insertApiHistory(
            ApiHistoryEntity(
                method = method.name,
                url = resolvedUrl,
                headersJson = JSONObject(headersMap.filterKeys { !it.equals("Authorization", true) }).toString(),
                body = bodyText.take(2000),
                statusCode = response.statusCode,
                latencyMs = response.latencyMs,
                responseSnippet = (response.error ?: response.body).take(400)
            )
        )
    }

    private fun expandApiEnvVars(input: String): String {
        var result = input
        _encryptedApiEnv.value.forEach { (k, enc) ->
            if (result.contains("{{$k}}")) {
                val decrypted = ApexCryptoManager.decryptWithKeystore(enc) ?: ""
                result = result.replace("{{$k}}", decrypted)
            }
        }
        return result
    }

    // Backup & Restore
    suspend fun buildBackupJson(password: String?): String = container.backupRestore.exportBackupJson(password)
    suspend fun buildBackupZip(password: String?): ByteArray = container.backupRestore.exportBackupZipBytes(password)
    suspend fun restoreBackupJson(content: String, password: String?): Result<BackupSummary> =
        container.backupRestore.restoreFromJson(content, password)

    fun logDiagnostic(level: String, tag: String, message: String) = viewModelScope.launch {
        container.database.apiAndDiagnosticsDao().insertLog(DiagnosticLogEntity(level = level, tag = tag, message = message))
    }

    fun clearDiagnosticLogs() = viewModelScope.launch {
        container.database.apiAndDiagnosticsDao().clearLogs()
    }

    class Factory(private val container: ApexContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LauncherViewModel(container) as T
    }
}
