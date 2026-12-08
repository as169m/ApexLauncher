package com.example.apex

import android.app.Application
import com.example.apex.core.backup.BackupRestoreManager
import com.example.apex.core.database.AliasEntity
import com.example.apex.core.database.ApexDatabase
import com.example.apex.core.database.BookmarkEntity
import com.example.apex.core.database.DiagnosticLogEntity
import com.example.apex.core.database.MacroEntity
import com.example.apex.core.database.WorkspaceEntity
import com.example.apex.core.datastore.LauncherPreferencesRepository
import com.example.apex.core.launcher.AppDiscoveryRepository
import com.example.apex.core.launcher.DefaultLauncherManager
import com.example.apex.core.model.AnimationType
import com.example.apex.core.model.DockPosition
import com.example.apex.core.model.LauncherMode
import com.example.apex.core.model.WallpaperPreset
import com.example.apex.core.systeminfo.NetworkDiagnosticsEngine
import com.example.apex.core.systeminfo.SystemMonitorRepository
import com.example.apex.core.widgets.ApexWidgetHostManager
import com.example.apex.engine.terminal.TerminalCommandEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ApexContainer(application: Application) {
    val database: ApexDatabase = ApexDatabase.getInstance(application)
    val prefs: LauncherPreferencesRepository = LauncherPreferencesRepository(application)
    val appDiscovery: AppDiscoveryRepository = AppDiscoveryRepository(application, database.appOverrideDao())
    val defaultLauncher: DefaultLauncherManager = DefaultLauncherManager(application)
    val systemMonitor: SystemMonitorRepository = SystemMonitorRepository(application)
    val networkDiagnostics: NetworkDiagnosticsEngine = NetworkDiagnosticsEngine()
    val widgetHost: ApexWidgetHostManager = ApexWidgetHostManager(application)
    val backupRestore: BackupRestoreManager = BackupRestoreManager(database)
    val terminalEngine: TerminalCommandEngine = TerminalCommandEngine()

    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        appDiscovery.registerPackageReceiver()
        initScope.launch {
            seedDefaultsIfNeeded()
            appDiscovery.refreshApps()
        }
    }

    private suspend fun seedDefaultsIfNeeded() {
        val wsDao = database.workspaceDao()
        val builtInWorkspaces = listOf(
            WorkspaceEntity("ws_dev", "Software Development", "IDE workspace & terminal tools", LauncherMode.VSCODE_WORKSPACE.id, "vscode", WallpaperPreset.DEEP_OBSIDIAN.id, AnimationType.NONE.id, DockPosition.TERMINAL_BAR.name, "Weekdays 09:00", true),
            WorkspaceEntity("ws_personal", "Personal", "Clean everyday launcher grid", LauncherMode.CLASSIC_GRID.id, "developer_default", WallpaperPreset.CYBERPUNK_CITY.id, AnimationType.FLOATING_PARTICLES.id, DockPosition.FLOATING.name, "Evenings", true),
            WorkspaceEntity("ws_terminal", "Linux Shell", "Command-line power workstation", LauncherMode.LINUX_TERMINAL.id, "developer_default", WallpaperPreset.DEEP_OBSIDIAN.id, AnimationType.FLOATING_PARTICLES.id, DockPosition.TERMINAL_BAR.name, "Manual", true),
            WorkspaceEntity("ws_office", "Office", "Meetings, tasks, and agenda", LauncherMode.PROFESSIONAL_WORKSTATION.id, "github_dark", WallpaperPreset.DEEP_OBSIDIAN.id, AnimationType.NONE.id, DockPosition.BOTTOM.name, "Weekdays", true),
            WorkspaceEntity("ws_freelance", "Freelancing", "Client projects and API tools", LauncherMode.PROFESSIONAL_WORKSTATION.id, "tokyo_night", WallpaperPreset.CIRCUIT_MACRO.id, AnimationType.CIRCUIT_PATHS.id, DockPosition.FLOATING.name, "Manual", true),
            WorkspaceEntity("ws_cyber", "Cybersecurity", "SOC telemetry & network diagnostics", LauncherMode.CYBERSECURITY_SOC.id, "kali", WallpaperPreset.CIRCUIT_MACRO.id, AnimationType.RADAR_SWEEP.id, DockPosition.TERMINAL_BAR.name, "Manual", true),
            WorkspaceEntity("ws_entertain", "Entertainment", "Cyberpunk HUD & media shortcuts", LauncherMode.CYBERPUNK_HUD.id, "cyberpunk", WallpaperPreset.CYBERPUNK_CITY.id, AnimationType.NEON_WAVE.id, DockPosition.FLOATING.name, "Weekends", true),
            WorkspaceEntity("ws_focus", "Focus Mode", "Zero-distraction AMOLED workspace", LauncherMode.MINIMAL_DEVELOPER.id, "amoled", WallpaperPreset.AMOLED_PURE.id, AnimationType.NONE.id, DockPosition.HIDDEN.name, "Manual", true),
            WorkspaceEntity("ws_matrix", "Matrix Mode", "Digital phosphor terminal canvas", LauncherMode.MATRIX_TERMINAL.id, "matrix", WallpaperPreset.TERMINAL_GRADIENT.id, AnimationType.MATRIX_RAIN.id, DockPosition.TEXT_ONLY.name, "Manual", true)
        )
        wsDao.insertAllIgnore(builtInWorkspaces)

        val termDao = database.terminalAndMacroDao()
        if (termDao.getAliasesOnce().isEmpty()) {
            termDao.upsertAlias(AliasEntity("ll", "apps --all"))
            termDao.upsertAlias(AliasEntity("fav", "apps --favorites"))
            termDao.upsertAlias(AliasEntity("sys", "sysinfo"))
            termDao.upsertAlias(AliasEntity("netstat", "network"))
        }

        if (termDao.getMacrosOnce().isEmpty()) {
            termDao.upsertMacro(
                MacroEntity(
                    name = "Coding Session",
                    commandTrigger = "coding",
                    actionsJson = """[{"type":"WORKSPACE","value":"ws_dev"},{"type":"THEME","value":"vscode"},{"type":"MODE","value":"vscode"}]""",
                    enabled = true
                )
            )
            termDao.upsertMacro(
                MacroEntity(
                    name = "Deep Focus",
                    commandTrigger = "focus-now",
                    actionsJson = """[{"type":"WORKSPACE","value":"ws_focus"},{"type":"THEME","value":"amoled"},{"type":"MODE","value":"minimal"}]""",
                    enabled = true
                )
            )
            termDao.upsertMacro(
                MacroEntity(
                    name = "SOC Ops View",
                    commandTrigger = "soc",
                    actionsJson = """[{"type":"WORKSPACE","value":"ws_cyber"},{"type":"THEME","value":"kali"},{"type":"MODE","value":"soc"}]""",
                    enabled = true
                )
            )
        }

        val prodDao = database.productivityDao()
        if (prodDao.getBookmarksOnce().isEmpty()) {
            prodDao.upsertBookmark(BookmarkEntity(title = "Android Developers", url = "https://developer.android.com", category = "Documentation"))
            prodDao.upsertBookmark(BookmarkEntity(title = "Kotlin Docs", url = "https://kotlinlang.org/docs/home.html", category = "Documentation"))
            prodDao.upsertBookmark(BookmarkEntity(title = "GitHub", url = "https://github.com", category = "Repository"))
        }

        database.apiAndDiagnosticsDao().insertLog(
            DiagnosticLogEntity(level = "INFO", tag = "Init", message = "Apex Launcher core engine initialized.")
        )
    }
}

class ApexApplication : Application() {
    lateinit var container: ApexContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = ApexContainer(this)
    }
}
