package com.example.apex.core.model

import androidx.compose.ui.graphics.Color

enum class LauncherMode(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val description: String
) {
    LINUX_TERMINAL("linux_terminal", "Linux Terminal", "Terminal", "Command-driven monospace shell with live system stats and history"),
    VSCODE_WORKSPACE("vscode", "VS Code Workspace", "VS Code", "IDE activity bar, categorized app explorer tree, tabs, and terminal panel"),
    CYBERPUNK_HUD("cyberpunk", "Cyberpunk HUD", "Cyberpunk", "Futuristic neon telemetry rings, live clock, and glowing shortcuts"),
    MATRIX_TERMINAL("matrix", "Matrix Terminal", "Matrix", "Digital rain canvas, transparent phosphor icons, and shell prompt"),
    MINIMAL_DEVELOPER("minimal", "Minimal Developer", "Minimal", "Distraction-free AMOLED black text list with large monospace clock"),
    PROFESSIONAL_WORKSTATION("workstation", "Professional Workstation", "Workstation", "Work/personal dashboard with agenda, tasks, notes, and projects"),
    CLASSIC_GRID("classic_grid", "Classic Grid", "Grid", "Multi-page icon grid with folders, dock, built-in and Android widgets"),
    CYBERSECURITY_SOC("soc", "Cybersecurity SOC", "SOC", "Security operations view of real network, VPN, permissions, and device state");

    companion object {
        fun fromId(id: String): LauncherMode = entries.firstOrNull { it.id == id } ?: LINUX_TERMINAL
    }
}

enum class AppCategory(val displayName: String, val colorHex: Long) {
    DEVELOPMENT("Development", 0xFF00D9FF),
    PROGRAMMING("Programming", 0xFF38BDF8),
    CYBERSECURITY("Cybersecurity", 0xFFFF4757),
    NETWORKING("Networking", 0xFF2DD4BF),
    DATABASES("Databases", 0xFFA78BFA),
    CLOUD_SERVICES("Cloud Services", 0xFF60A5FA),
    COMMUNICATION("Communication", 0xFF00FF88),
    SOCIAL_MEDIA("Social Media", 0xFFF472B6),
    PRODUCTIVITY("Productivity", 0xFFF59E0B),
    FINANCE("Finance", 0xFF10B981),
    BANKING("Banking", 0xFF34D399),
    SHOPPING("Shopping", 0xFFFB923C),
    PHOTOGRAPHY("Photography", 0xFFE879F9),
    ENTERTAINMENT("Entertainment", 0xFFEC4899),
    GAMES("Games", 0xFF8B5CF6),
    UTILITIES("Utilities", 0xFF94A3B8),
    SYSTEM_TOOLS("System Tools", 0xFF64748B),
    BUSINESS("Business", 0xFF0EA5E9),
    EDUCATION("Education", 0xFFFACC15),
    TRAVEL("Travel", 0xFF22D3EE),
    UNCATEGORIZED("Uncategorized", 0xFF475569);

    companion object {
        fun fromName(name: String): AppCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.displayName.equals(name, ignoreCase = true) }
                ?: UNCATEGORIZED
    }
}

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val customLabel: String? = null,
    val category: AppCategory = AppCategory.UNCATEGORIZED,
    val isManualCategory: Boolean = false,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isPrivate: Boolean = false,
    val isSystemApp: Boolean = false,
    val versionName: String = "",
    val firstInstallTime: Long = 0L,
    val lastUpdateTime: Long = 0L,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val userSerialNumber: Long = 0L
) {
    val displayLabel: String get() = customLabel?.takeIf { it.isNotBlank() } ?: label
}

enum class AppDrawerStyle(val displayName: String) {
    GRID("Traditional Grid"),
    ALPHABETICAL_LIST("Alphabetical List"),
    TERMINAL_LIST("Terminal List"),
    IDE_EXPLORER("IDE Explorer"),
    CATEGORIZED_CARDS("Categorized Cards"),
    COMPACT_TEXT("Compact Text"),
    RECENT("Recent Apps"),
    FREQUENT("Frequent Apps")
}

enum class AppSortOrder(val displayName: String) {
    NAME_ASC("Name (A-Z)"),
    INSTALL_DATE("Install Date"),
    LAST_UPDATE("Last Updated"),
    FREQUENCY("Most Used"),
    RECENT("Recently Used")
}

enum class IconShapeStyle(val displayName: String, val cornerPercent: Int) {
    CIRCLE("Circle", 50),
    ROUNDED_SQUARE("Rounded Square", 24),
    SQUARE("Square", 6),
    SQUIRCLE("Squircle", 34),
    TERMINAL_TEXT("Terminal Text", 12),
    OUTLINE("Outline Neon", 20),
    MONOCHROME("Monochrome", 24)
}

enum class DockPosition(val displayName: String) {
    BOTTOM("Bottom Dock"),
    FLOATING("Floating Dock"),
    TERMINAL_BAR("Terminal Shortcut Dock"),
    TEXT_ONLY("Text-Based Dock"),
    HIDDEN("Hidden Dock")
}

enum class AnimationType(val id: String, val displayName: String) {
    NONE("none", "Static (No Animation)"),
    MATRIX_RAIN("matrix_rain", "Matrix Digital Rain"),
    FALLING_CODE("falling_code", "Falling Source Code"),
    FLOATING_PARTICLES("particles", "Floating Particles"),
    CIRCUIT_PATHS("circuit", "Animated Circuit Paths"),
    BINARY_RAIN("binary", "Binary Rain"),
    DIGITAL_GRID("grid", "Digital Cyber Grid"),
    STARFIELD("starfield", "Deep Starfield"),
    NEON_WAVE("neon_wave", "Neon Sine Wave"),
    RADAR_SWEEP("radar", "SOC Radar Sweep"),
    CRT_SCANLINES("crt", "Retro CRT Scanlines");

    companion object {
        fun fromId(id: String): AnimationType = entries.firstOrNull { it.id == id } ?: MATRIX_RAIN
    }
}

enum class PerformanceMode(val displayName: String, val targetFps: Int, val animationsEnabled: Boolean) {
    MAXIMUM("Maximum Performance", 60, true),
    BALANCED("Balanced", 30, true),
    BATTERY_SAVER("Battery Saver", 15, false),
    MINIMAL("Minimal", 15, false),
    ULTRA_AMOLED("Ultra AMOLED", 15, false)
}

enum class GestureType(val displayName: String) {
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press")
}

enum class GestureAction(val displayName: String) {
    OPEN_APP_DRAWER("Open App Drawer"),
    OPEN_COMMAND_PALETTE("Open Command Palette"),
    OPEN_TERMINAL_MODE("Switch to Terminal Mode"),
    NEXT_WORKSPACE("Switch Next Workspace"),
    PREV_WORKSPACE("Switch Previous Workspace"),
    OPEN_DEV_DASHBOARD("Open Developer Dashboard"),
    OPEN_SYSTEM_SETTINGS("Open System Settings"),
    OPEN_FOCUS_MODE("Open Focus Mode"),
    CYCLE_THEME("Toggle / Cycle Theme"),
    OPEN_HOME_EDITOR("Open Home Screen Editor"),
    OPEN_STANDBY_CLOCK("Open Decorative Standby Screen"),
    NONE("No Action")
}

enum class BuiltInWidgetType(val displayName: String) {
    DIGITAL_CLOCK("Digital Clock"),
    BINARY_CLOCK("Binary Clock"),
    TERMINAL_CLOCK("Terminal Clock"),
    BATTERY_TELEMETRY("Battery Telemetry"),
    MEMORY_STORAGE("Memory & Storage"),
    NETWORK_STATUS("Network Status"),
    UPTIME_CARD("Device Uptime"),
    DAILY_TASKS("Daily Tasks"),
    QUICK_NOTES("Quick Notes"),
    FAVORITE_APPS("Favorite Apps"),
    FOCUS_TIMER("Focus Timer"),
    DEV_SHORTCUTS("Developer Shortcuts")
}

enum class WidgetStyle(val displayName: String) {
    TERMINAL_TEXT("Terminal Text"),
    CIRCULAR_HUD("Circular HUD"),
    PROGRESS_BARS("Horizontal Progress"),
    GLASS_CARD("Glassmorphism"),
    MINIMAL_CARD("Minimal Card"),
    ASCII_BOX("ASCII Box")
}

enum class WallpaperPreset(val id: String, val displayName: String, val subtitle: String) {
    DEEP_OBSIDIAN("deep_obsidian", "Midnight Obsidian", "Pure developer dark slate"),
    CYBERPUNK_CITY("cyberpunk_city", "Cyberpunk Skyline", "Generated neon skyline art"),
    CIRCUIT_MACRO("circuit_macro", "Circuit Trace Macro", "Generated emerald circuit board"),
    AMOLED_PURE("amoled_pure", "AMOLED Pitch Black", "0% pixel power pure black"),
    TERMINAL_GRADIENT("terminal_grad", "Terminal Phosphor", "Deep forest emerald glow"),
    SYNTH_GRID("synth_grid", "Vapor Violet", "Deep violet & cyan gradient"),
    CUSTOM_GALLERY("custom_gallery", "Gallery Photo", "Selected via Android Photo Picker");

    companion object {
        fun fromId(id: String): WallpaperPreset = entries.firstOrNull { it.id == id } ?: CYBERPUNK_CITY
    }
}

data class WallpaperConfig(
    val preset: WallpaperPreset = WallpaperPreset.CYBERPUNK_CITY,
    val customUri: String? = null,
    val dimOverlay: Float = 0.55f,
    val blurRadius: Float = 0f,
    val tintAlpha: Float = 0.12f,
    val vignette: Float = 0.35f,
    val animationType: AnimationType = AnimationType.FLOATING_PARTICLES,
    val animationSpeed: Float = 1.0f,
    val animationDensity: Float = 0.6f,
    val animationOpacity: Float = 0.45f
)

enum class FontChoice(val id: String, val displayName: String) {
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono"),
    FIRA_CODE("fira_code", "Fira Code"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk"),
    INTER("inter", "Inter Clean");

    companion object {
        fun fromId(id: String): FontChoice = entries.firstOrNull { it.id == id } ?: JETBRAINS_MONO
    }
}

enum class TerminalPromptFormat(val id: String, val preview: String) {
    STANDARD("standard", "user@host:~$"),
    DECORATIVE_ROOT("decorative_root", "root@host:~# (decorative)"),
    PATH_ARROW("path_arrow", "apex:/home/dev >"),
    DEV_BRACKET("dev_bracket", "[DEV] ~/workspace $");

    fun format(user: String, host: String): String = when (this) {
        STANDARD -> "$user@$host:~$"
        DECORATIVE_ROOT -> "root@$host:~#"
        PATH_ARROW -> "$host:/home/$user >"
        DEV_BRACKET -> "[DEV] ~/$user $"
    }

    companion object {
        fun fromId(id: String): TerminalPromptFormat = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

data class UserIdentityConfig(
    val displayName: String = "Developer",
    val username: String = "developer",
    val hostname: String = "apex",
    val title: String = "Software Architect",
    val greeting: String = "System ready. Welcome, Developer.",
    val motto: String = "Build fast. Stay offline-first.",
    val promptFormat: TerminalPromptFormat = TerminalPromptFormat.STANDARD,
    val avatarUri: String? = null
)

data class ApexThemeConfig(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean = true,
    val backgroundHex: Long,
    val surfaceHex: Long,
    val elevatedSurfaceHex: Long,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val textPrimaryHex: Long,
    val textMutedHex: Long,
    val successHex: Long,
    val warningHex: Long,
    val errorHex: Long,
    val borderHex: Long,
    val fontChoice: FontChoice = FontChoice.JETBRAINS_MONO,
    val cornerRadiusDp: Int = 12,
    val panelOpacity: Float = 0.88f,
    val recommendedAnimation: AnimationType = AnimationType.FLOATING_PARTICLES
) {
    val background: Color get() = Color(backgroundHex)
    val surface: Color get() = Color(surfaceHex)
    val elevatedSurface: Color get() = Color(elevatedSurfaceHex)
    val primary: Color get() = Color(primaryHex)
    val secondary: Color get() = Color(secondaryHex)
    val accent: Color get() = Color(accentHex)
    val textPrimary: Color get() = Color(textPrimaryHex)
    val textMuted: Color get() = Color(textMutedHex)
    val success: Color get() = Color(successHex)
    val warning: Color get() = Color(warningHex)
    val error: Color get() = Color(errorHex)
    val border: Color get() = Color(borderHex)
}

enum class TerminalLineType {
    COMMAND, OUTPUT, SUCCESS, WARNING, ERROR, INFO, SYSTEM_HEADER
}

data class TerminalLine(
    val id: Long = System.nanoTime(),
    val text: String,
    val type: TerminalLineType = TerminalLineType.OUTPUT,
    val timestamp: Long = System.currentTimeMillis()
)

data class SystemSnapshot(
    val manufacturer: String = android.os.Build.MANUFACTURER,
    val model: String = android.os.Build.MODEL,
    val androidVersion: String = android.os.Build.VERSION.RELEASE,
    val sdkInt: Int = android.os.Build.VERSION.SDK_INT,
    val securityPatch: String = android.os.Build.VERSION.SECURITY_PATCH,
    val cpuAbis: String = android.os.Build.SUPPORTED_ABIS.joinToString(", "),
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val uptimeFormatted: String = "00h 00m",
    val screenResolution: String = "Unknown",
    val screenDensityDpi: Int = 0,
    val refreshRateHz: Float = 60f,
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val powerSource: String = "Battery",
    val batteryTempC: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val batteryHealth: String = "Unknown",
    val isBatterySaver: Boolean = false,
    val totalRamBytes: Long = 0L,
    val availRamBytes: Long = 0L,
    val isLowMemory: Boolean = false,
    val appMemoryMb: Long = 0L,
    val totalStorageBytes: Long = 0L,
    val availStorageBytes: Long = 0L,
    val thermalStatus: String = "Nominal",
    val networkType: String = "Disconnected",
    val hasInternet: Boolean = false,
    val isVpnActive: Boolean = false,
    val localIp: String = "Unavailable",
    val rxBytes: Long = -1L,
    val txBytes: Long = -1L
) {
    val usedRamBytes: Long get() = (totalRamBytes - availRamBytes).coerceAtLeast(0L)
    val ramUsageFraction: Float get() = if (totalRamBytes > 0) usedRamBytes.toFloat() / totalRamBytes else 0f
    val usedStorageBytes: Long get() = (totalStorageBytes - availStorageBytes).coerceAtLeast(0L)
    val storageUsageFraction: Float get() = if (totalStorageBytes > 0) usedStorageBytes.toFloat() / totalStorageBytes else 0f
}

data class LauncherNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val preview: String,
    val isRedacted: Boolean,
    val category: String,
    val postTime: Long,
    val isClearable: Boolean
)

data class UsageStatItem(
    val packageName: String,
    val appLabel: String,
    val category: AppCategory,
    val totalTimeMs: Long,
    val lastTimeUsed: Long
)

data class NetworkDiagnosticResult(
    val title: String,
    val details: String,
    val latencyMs: Long? = null,
    val isSuccess: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

enum class ApiHttpMethod { GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS }

data class ApiResponseData(
    val statusCode: Int,
    val statusMessage: String,
    val latencyMs: Long,
    val headers: Map<String, String>,
    val body: String,
    val tlsVersion: String? = null,
    val error: String? = null
)

data class DockConfig(
    val position: DockPosition = DockPosition.FLOATING,
    val iconCount: Int = 5,
    val showLabels: Boolean = false,
    val transparency: Float = 0.85f,
    val cornerRadiusDp: Int = 20
)

data class HomeGridConfig(
    val rows: Int = 5,
    val columns: Int = 4,
    val iconSizeDp: Int = 50,
    val iconShape: IconShapeStyle = IconShapeStyle.ROUNDED_SQUARE,
    val showLabels: Boolean = true,
    val locked: Boolean = false
)
