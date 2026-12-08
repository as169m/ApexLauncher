package com.example.apex.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.apex.core.model.AnimationType
import com.example.apex.core.model.AppDrawerStyle
import com.example.apex.core.model.AppSortOrder
import com.example.apex.core.model.DockConfig
import com.example.apex.core.model.DockPosition
import com.example.apex.core.model.FontChoice
import com.example.apex.core.model.GestureAction
import com.example.apex.core.model.GestureType
import com.example.apex.core.model.HomeGridConfig
import com.example.apex.core.model.IconShapeStyle
import com.example.apex.core.model.LauncherMode
import com.example.apex.core.model.PerformanceMode
import com.example.apex.core.model.TerminalPromptFormat
import com.example.apex.core.model.UserIdentityConfig
import com.example.apex.core.model.WallpaperConfig
import com.example.apex.core.model.WallpaperPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.apexDataStore: DataStore<Preferences> by preferencesDataStore(name = "apex_launcher_prefs")

data class LauncherPrefsState(
    val onboardingCompleted: Boolean = false,
    val bootAnimationEnabled: Boolean = true,
    val activeMode: LauncherMode = LauncherMode.LINUX_TERMINAL,
    val activeThemeId: String = "developer_default",
    val activeWorkspaceId: String = "ws_dev",
    val fontChoice: FontChoice = FontChoice.JETBRAINS_MONO,
    val fontScale: Float = 1.0f,
    val drawerStyle: AppDrawerStyle = AppDrawerStyle.GRID,
    val drawerSortOrder: AppSortOrder = AppSortOrder.NAME_ASC,
    val wallpaper: WallpaperConfig = WallpaperConfig(),
    val dock: DockConfig = DockConfig(),
    val grid: HomeGridConfig = HomeGridConfig(),
    val identity: UserIdentityConfig = UserIdentityConfig(),
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    val gestures: Map<GestureType, GestureAction> = defaultGestures(),
    val hideNotificationPreviews: Boolean = true,
    val screenshotProtection: Boolean = false,
    val privacyPinHash: String = "",
    val focusModeActive: Boolean = false,
    val focusAllowedPackagesCsv: String = "",
    val reducedMotion: Boolean = false
)

fun defaultGestures(): Map<GestureType, GestureAction> = mapOf(
    GestureType.SWIPE_UP to GestureAction.OPEN_APP_DRAWER,
    GestureType.SWIPE_DOWN to GestureAction.OPEN_COMMAND_PALETTE,
    GestureType.SWIPE_LEFT to GestureAction.NEXT_WORKSPACE,
    GestureType.SWIPE_RIGHT to GestureAction.PREV_WORKSPACE,
    GestureType.DOUBLE_TAP to GestureAction.OPEN_STANDBY_CLOCK,
    GestureType.LONG_PRESS to GestureAction.OPEN_HOME_EDITOR
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val BOOT_ANIM_ENABLED = booleanPreferencesKey("boot_anim_enabled")
        val ACTIVE_MODE = stringPreferencesKey("active_mode")
        val ACTIVE_THEME = stringPreferencesKey("active_theme")
        val ACTIVE_WORKSPACE = stringPreferencesKey("active_workspace")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val DRAWER_STYLE = stringPreferencesKey("drawer_style")
        val DRAWER_SORT = stringPreferencesKey("drawer_sort")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val WALLPAPER_BLUR = floatPreferencesKey("wallpaper_blur")
        val WALLPAPER_VIGNETTE = floatPreferencesKey("wallpaper_vignette")
        val ANIM_TYPE = stringPreferencesKey("anim_type")
        val ANIM_SPEED = floatPreferencesKey("anim_speed")
        val ANIM_DENSITY = floatPreferencesKey("anim_density")
        val ANIM_OPACITY = floatPreferencesKey("anim_opacity")
        val DOCK_POS = stringPreferencesKey("dock_pos")
        val DOCK_COUNT = intPreferencesKey("dock_count")
        val DOCK_LABELS = booleanPreferencesKey("dock_labels")
        val DOCK_ALPHA = floatPreferencesKey("dock_alpha")
        val DOCK_RADIUS = intPreferencesKey("dock_radius")
        val GRID_ROWS = intPreferencesKey("grid_rows")
        val GRID_COLS = intPreferencesKey("grid_cols")
        val GRID_ICON_SIZE = intPreferencesKey("grid_icon_size")
        val GRID_ICON_SHAPE = stringPreferencesKey("grid_icon_shape")
        val GRID_LABELS = booleanPreferencesKey("grid_labels")
        val GRID_LOCKED = booleanPreferencesKey("grid_locked")
        val ID_DISPLAY_NAME = stringPreferencesKey("id_display_name")
        val ID_USERNAME = stringPreferencesKey("id_username")
        val ID_HOSTNAME = stringPreferencesKey("id_hostname")
        val ID_TITLE = stringPreferencesKey("id_title")
        val ID_GREETING = stringPreferencesKey("id_greeting")
        val ID_MOTTO = stringPreferencesKey("id_motto")
        val ID_PROMPT_FMT = stringPreferencesKey("id_prompt_fmt")
        val ID_AVATAR_URI = stringPreferencesKey("id_avatar_uri")
        val PERF_MODE = stringPreferencesKey("perf_mode")
        val HIDE_NOTIF_PREVIEWS = booleanPreferencesKey("hide_notif_previews")
        val SCREENSHOT_PROTECT = booleanPreferencesKey("screenshot_protect")
        val PRIVACY_PIN_HASH = stringPreferencesKey("privacy_pin_hash")
        val FOCUS_ACTIVE = booleanPreferencesKey("focus_active")
        val FOCUS_ALLOWED_CSV = stringPreferencesKey("focus_allowed_csv")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        fun gestureKey(type: GestureType) = stringPreferencesKey("gesture_${type.name}")
    }

    val prefsFlow: Flow<LauncherPrefsState> = context.apexDataStore.data.map { p ->
        val gestures = GestureType.entries.associateWith { type ->
            val saved = p[Keys.gestureKey(type)]
            GestureAction.entries.firstOrNull { it.name == saved } ?: defaultGestures().getValue(type)
        }
        LauncherPrefsState(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            bootAnimationEnabled = p[Keys.BOOT_ANIM_ENABLED] ?: true,
            activeMode = LauncherMode.fromId(p[Keys.ACTIVE_MODE] ?: LauncherMode.LINUX_TERMINAL.id),
            activeThemeId = p[Keys.ACTIVE_THEME] ?: "developer_default",
            activeWorkspaceId = p[Keys.ACTIVE_WORKSPACE] ?: "ws_dev",
            fontChoice = FontChoice.fromId(p[Keys.FONT_CHOICE] ?: FontChoice.JETBRAINS_MONO.id),
            fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
            drawerStyle = AppDrawerStyle.entries.firstOrNull { it.name == p[Keys.DRAWER_STYLE] } ?: AppDrawerStyle.GRID,
            drawerSortOrder = AppSortOrder.entries.firstOrNull { it.name == p[Keys.DRAWER_SORT] } ?: AppSortOrder.NAME_ASC,
            wallpaper = WallpaperConfig(
                preset = WallpaperPreset.fromId(p[Keys.WALLPAPER_PRESET] ?: WallpaperPreset.CYBERPUNK_CITY.id),
                customUri = p[Keys.WALLPAPER_URI]?.takeIf { it.isNotBlank() },
                dimOverlay = p[Keys.WALLPAPER_DIM] ?: 0.55f,
                blurRadius = p[Keys.WALLPAPER_BLUR] ?: 0f,
                vignette = p[Keys.WALLPAPER_VIGNETTE] ?: 0.35f,
                animationType = AnimationType.fromId(p[Keys.ANIM_TYPE] ?: AnimationType.FLOATING_PARTICLES.id),
                animationSpeed = p[Keys.ANIM_SPEED] ?: 1.0f,
                animationDensity = p[Keys.ANIM_DENSITY] ?: 0.6f,
                animationOpacity = p[Keys.ANIM_OPACITY] ?: 0.45f
            ),
            dock = DockConfig(
                position = DockPosition.entries.firstOrNull { it.name == p[Keys.DOCK_POS] } ?: DockPosition.FLOATING,
                iconCount = p[Keys.DOCK_COUNT] ?: 5,
                showLabels = p[Keys.DOCK_LABELS] ?: false,
                transparency = p[Keys.DOCK_ALPHA] ?: 0.85f,
                cornerRadiusDp = p[Keys.DOCK_RADIUS] ?: 20
            ),
            grid = HomeGridConfig(
                rows = p[Keys.GRID_ROWS] ?: 5,
                columns = p[Keys.GRID_COLS] ?: 4,
                iconSizeDp = p[Keys.GRID_ICON_SIZE] ?: 50,
                iconShape = IconShapeStyle.entries.firstOrNull { it.name == p[Keys.GRID_ICON_SHAPE] } ?: IconShapeStyle.ROUNDED_SQUARE,
                showLabels = p[Keys.GRID_LABELS] ?: true,
                locked = p[Keys.GRID_LOCKED] ?: false
            ),
            identity = UserIdentityConfig(
                displayName = p[Keys.ID_DISPLAY_NAME] ?: "Developer",
                username = p[Keys.ID_USERNAME] ?: "developer",
                hostname = p[Keys.ID_HOSTNAME] ?: "apex",
                title = p[Keys.ID_TITLE] ?: "Software Architect",
                greeting = p[Keys.ID_GREETING] ?: "System ready. Welcome, Developer.",
                motto = p[Keys.ID_MOTTO] ?: "Build fast. Stay offline-first.",
                promptFormat = TerminalPromptFormat.fromId(p[Keys.ID_PROMPT_FMT] ?: TerminalPromptFormat.STANDARD.id),
                avatarUri = p[Keys.ID_AVATAR_URI]?.takeIf { it.isNotBlank() }
            ),
            performanceMode = PerformanceMode.entries.firstOrNull { it.name == p[Keys.PERF_MODE] } ?: PerformanceMode.BALANCED,
            gestures = gestures,
            hideNotificationPreviews = p[Keys.HIDE_NOTIF_PREVIEWS] ?: true,
            screenshotProtection = p[Keys.SCREENSHOT_PROTECT] ?: false,
            privacyPinHash = p[Keys.PRIVACY_PIN_HASH] ?: "",
            focusModeActive = p[Keys.FOCUS_ACTIVE] ?: false,
            focusAllowedPackagesCsv = p[Keys.FOCUS_ALLOWED_CSV] ?: "",
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) = context.apexDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    suspend fun setBootAnimationEnabled(enabled: Boolean) = context.apexDataStore.edit { it[Keys.BOOT_ANIM_ENABLED] = enabled }
    suspend fun setActiveMode(mode: LauncherMode) = context.apexDataStore.edit { it[Keys.ACTIVE_MODE] = mode.id }
    suspend fun setActiveTheme(themeId: String) = context.apexDataStore.edit { it[Keys.ACTIVE_THEME] = themeId }
    suspend fun setActiveWorkspace(workspaceId: String) = context.apexDataStore.edit { it[Keys.ACTIVE_WORKSPACE] = workspaceId }
    suspend fun setFontChoice(font: FontChoice) = context.apexDataStore.edit { it[Keys.FONT_CHOICE] = font.id }
    suspend fun setFontScale(scale: Float) = context.apexDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.8f, 1.4f) }
    suspend fun setDrawerStyle(style: AppDrawerStyle) = context.apexDataStore.edit { it[Keys.DRAWER_STYLE] = style.name }
    suspend fun setDrawerSortOrder(order: AppSortOrder) = context.apexDataStore.edit { it[Keys.DRAWER_SORT] = order.name }
    suspend fun setPerformanceMode(mode: PerformanceMode) = context.apexDataStore.edit { it[Keys.PERF_MODE] = mode.name }
    suspend fun setReducedMotion(reduced: Boolean) = context.apexDataStore.edit { it[Keys.REDUCED_MOTION] = reduced }
    suspend fun setHideNotificationPreviews(hide: Boolean) = context.apexDataStore.edit { it[Keys.HIDE_NOTIF_PREVIEWS] = hide }
    suspend fun setScreenshotProtection(enabled: Boolean) = context.apexDataStore.edit { it[Keys.SCREENSHOT_PROTECT] = enabled }
    suspend fun setPrivacyPinHash(hash: String) = context.apexDataStore.edit { it[Keys.PRIVACY_PIN_HASH] = hash }
    suspend fun setFocusMode(active: Boolean, allowedCsv: String? = null) = context.apexDataStore.edit {
        it[Keys.FOCUS_ACTIVE] = active
        if (allowedCsv != null) it[Keys.FOCUS_ALLOWED_CSV] = allowedCsv
    }

    suspend fun updateWallpaper(config: WallpaperConfig) = context.apexDataStore.edit {
        it[Keys.WALLPAPER_PRESET] = config.preset.id
        it[Keys.WALLPAPER_URI] = config.customUri.orEmpty()
        it[Keys.WALLPAPER_DIM] = config.dimOverlay
        it[Keys.WALLPAPER_BLUR] = config.blurRadius
        it[Keys.WALLPAPER_VIGNETTE] = config.vignette
        it[Keys.ANIM_TYPE] = config.animationType.id
        it[Keys.ANIM_SPEED] = config.animationSpeed
        it[Keys.ANIM_DENSITY] = config.animationDensity
        it[Keys.ANIM_OPACITY] = config.animationOpacity
    }

    suspend fun updateDock(config: DockConfig) = context.apexDataStore.edit {
        it[Keys.DOCK_POS] = config.position.name
        it[Keys.DOCK_COUNT] = config.iconCount.coerceIn(3, 7)
        it[Keys.DOCK_LABELS] = config.showLabels
        it[Keys.DOCK_ALPHA] = config.transparency
        it[Keys.DOCK_RADIUS] = config.cornerRadiusDp
    }

    suspend fun updateGrid(config: HomeGridConfig) = context.apexDataStore.edit {
        it[Keys.GRID_ROWS] = config.rows.coerceIn(3, 7)
        it[Keys.GRID_COLS] = config.columns.coerceIn(3, 6)
        it[Keys.GRID_ICON_SIZE] = config.iconSizeDp.coerceIn(36, 72)
        it[Keys.GRID_ICON_SHAPE] = config.iconShape.name
        it[Keys.GRID_LABELS] = config.showLabels
        it[Keys.GRID_LOCKED] = config.locked
    }

    suspend fun updateIdentity(identity: UserIdentityConfig) = context.apexDataStore.edit {
        it[Keys.ID_DISPLAY_NAME] = identity.displayName
        it[Keys.ID_USERNAME] = identity.username
        it[Keys.ID_HOSTNAME] = identity.hostname
        it[Keys.ID_TITLE] = identity.title
        it[Keys.ID_GREETING] = identity.greeting
        it[Keys.ID_MOTTO] = identity.motto
        it[Keys.ID_PROMPT_FMT] = identity.promptFormat.id
        it[Keys.ID_AVATAR_URI] = identity.avatarUri.orEmpty()
    }

    suspend fun setGesture(type: GestureType, action: GestureAction) = context.apexDataStore.edit {
        it[Keys.gestureKey(type)] = action.name
    }

    suspend fun resetAll() = context.apexDataStore.edit { it.clear() }
}
