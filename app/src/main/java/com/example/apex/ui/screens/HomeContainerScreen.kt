package com.example.apex.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apex.core.model.AnimationType
import com.example.apex.core.model.DockConfig
import com.example.apex.core.model.DockPosition
import com.example.apex.core.model.GestureType
import com.example.apex.core.model.LauncherMode
import com.example.apex.engine.animation.ApexWallpaperBackground
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.ui.components.ApexBadgeChip
import com.example.apex.ui.components.rememberCurrentTimeText
import com.example.apex.ui.viewmodel.LauncherViewModel
import kotlin.math.abs

@Composable
fun HomeContainerScreen(
    viewModel: LauncherViewModel,
    onNavigate: (String) -> Unit
) {
    val theme = LocalApexTheme.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val workspaces by viewModel.workspaces.collectAsStateWithLifecycle()
    val snapshot by viewModel.systemSnapshot.collectAsStateWithLifecycle()
    val lines by viewModel.terminalLines.collectAsStateWithLifecycle()
    val homeItems by viewModel.homeItems.collectAsStateWithLifecycle()
    val widgetInstances by viewModel.widgetInstances.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val paletteVisible by viewModel.commandPaletteVisible.collectAsStateWithLifecycle()
    val standbyVisible by viewModel.standbyVisible.collectAsStateWithLifecycle()

    val activeWorkspace = remember(workspaces, prefs.activeWorkspaceId) {
        workspaces.firstOrNull { it.id == prefs.activeWorkspaceId }
    }
    val allowedFocus = remember(prefs.focusAllowedPackagesCsv) {
        prefs.focusAllowedPackagesCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(prefs.gestures) {
                detectTapGestures(
                    onDoubleTap = { viewModel.handleGesture(GestureType.DOUBLE_TAP) },
                    onLongPress = { viewModel.handleGesture(GestureType.LONG_PRESS) }
                )
            }
            .pointerInput(prefs.gestures) {
                detectDragGestures(
                    onDragStart = { dragX = 0f; dragY = 0f },
                    onDragEnd = {
                        val threshold = 110f
                        if (abs(dragY) > abs(dragX) && abs(dragY) > threshold) {
                            if (dragY < 0) viewModel.handleGesture(GestureType.SWIPE_UP)
                            else viewModel.handleGesture(GestureType.SWIPE_DOWN)
                        } else if (abs(dragX) > threshold) {
                            if (dragX < 0) viewModel.handleGesture(GestureType.SWIPE_LEFT)
                            else viewModel.handleGesture(GestureType.SWIPE_RIGHT)
                        }
                    },
                    onDrag = { _, dragAmount ->
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                    }
                )
            }
    ) {
        // Wallpaper & Lifecycle-aware Animation Layer
        ApexWallpaperBackground(
            wallpaper = prefs.wallpaper,
            theme = theme,
            performanceMode = prefs.performanceMode,
            isBatterySaver = snapshot.isBatterySaver,
            reducedMotion = prefs.reducedMotion,
            forceAnimation = if (prefs.activeMode == LauncherMode.MATRIX_TERMINAL) AnimationType.MATRIX_RAIN else null
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Compact Top Workspace & Mode Switcher Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ApexBadgeChip(
                    text = activeWorkspace?.name ?: "Workspace",
                    color = theme.accent,
                    selected = true,
                    onClick = { onNavigate("workspace_manager") },
                    modifier = Modifier.testTag("home_workspace_chip")
                )
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LauncherMode.entries.forEach { mode ->
                        ApexBadgeChip(
                            text = mode.shortLabel,
                            color = theme.primary,
                            selected = prefs.activeMode == mode,
                            onClick = { viewModel.setMode(mode) },
                            modifier = Modifier.testTag("mode_chip_${mode.id}")
                        )
                    }
                }
                IconButton(
                    onClick = { viewModel.setCommandPaletteVisible(true) },
                    modifier = Modifier.size(38.dp).testTag("home_palette_button")
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Open Command Palette", tint = theme.primary)
                }
            }

            // Active Launcher Mode Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (prefs.activeMode) {
                    LauncherMode.LINUX_TERMINAL -> LinuxTerminalHomeMode(
                        viewModel = viewModel,
                        identity = prefs.identity,
                        snapshot = snapshot,
                        lines = lines,
                        apps = apps,
                        onNavigate = onNavigate
                    )
                    LauncherMode.VSCODE_WORKSPACE -> VsCodeWorkspaceHomeMode(
                        viewModel = viewModel,
                        apps = apps,
                        snapshot = snapshot,
                        lines = lines,
                        onNavigate = onNavigate
                    )
                    LauncherMode.CYBERPUNK_HUD -> CyberpunkHudHomeMode(
                        viewModel = viewModel,
                        snapshot = snapshot,
                        apps = apps,
                        notifications = notifications,
                        onNavigate = onNavigate
                    )
                    LauncherMode.MATRIX_TERMINAL -> MatrixTerminalHomeMode(
                        viewModel = viewModel,
                        snapshot = snapshot,
                        apps = apps,
                        onNavigate = onNavigate
                    )
                    LauncherMode.MINIMAL_DEVELOPER -> MinimalDeveloperHomeMode(
                        viewModel = viewModel,
                        apps = apps,
                        notifications = notifications,
                        focusActive = prefs.focusModeActive,
                        allowedFocusPackages = allowedFocus
                    )
                    LauncherMode.PROFESSIONAL_WORKSTATION -> ProfessionalWorkstationHomeMode(
                        viewModel = viewModel,
                        snapshot = snapshot,
                        apps = apps,
                        tasks = tasks,
                        notes = notes,
                        projects = projects,
                        onNavigate = onNavigate
                    )
                    LauncherMode.CLASSIC_GRID -> ClassicGridHomeMode(
                        viewModel = viewModel,
                        grid = prefs.grid,
                        snapshot = snapshot,
                        apps = apps,
                        homeItems = homeItems,
                        widgetInstances = widgetInstances,
                        tasks = tasks,
                        notes = notes,
                        timerState = timerState,
                        notifications = notifications,
                        onNavigate = onNavigate
                    )
                    LauncherMode.CYBERSECURITY_SOC -> CybersecuritySocHomeMode(
                        viewModel = viewModel,
                        snapshot = snapshot,
                        apps = apps,
                        onNavigate = onNavigate
                    )
                }
            }

            // Configurable Launcher Dock
            if (prefs.dock.position != DockPosition.HIDDEN) {
                ApexLauncherDock(
                    dock = prefs.dock,
                    onOpenDrawer = { onNavigate("app_drawer") },
                    onOpenPalette = { viewModel.setCommandPaletteVisible(true) },
                    onOpenDev = { onNavigate("dev_dashboard") },
                    onOpenThemes = { onNavigate("theme_studio") },
                    onOpenSettings = { onNavigate("settings_hub") }
                )
            }
        }

        // VS Code-Style Global Command Palette Overlay
        if (paletteVisible) {
            CommandPaletteOverlay(
                viewModel = viewModel,
                onDismiss = { viewModel.setCommandPaletteVisible(false) }
            )
        }

        // Optional Decorative AMOLED Standby Screen (clearly distinguished from system lock screen)
        if (standbyVisible) {
            DecorativeStandbyOverlay(
                batteryPercent = snapshot.batteryPercent,
                networkType = snapshot.networkType,
                onDismiss = { viewModel.setStandbyVisible(false) }
            )
        }
    }
}

@Composable
private fun ApexLauncherDock(
    dock: DockConfig,
    onOpenDrawer: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenDev: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val theme = LocalApexTheme.current
    val padH = if (dock.position == DockPosition.FLOATING) 14.dp else 4.dp
    val padV = if (dock.position == DockPosition.FLOATING) 8.dp else 4.dp
    val shape = RoundedCornerShape(dock.cornerRadiusDp.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = padH, vertical = padV),
        shape = shape,
        color = theme.surface.copy(alpha = dock.transparency.coerceIn(0.4f, 0.98f)),
        border = BorderStroke(1.dp, theme.border.copy(alpha = 0.85f))
    ) {
        if (dock.position == DockPosition.TEXT_ONLY || dock.position == DockPosition.TERMINAL_BAR) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text("[APPS]", color = theme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onOpenDrawer).testTag("dock_apps"))
                Text("[CMD]", color = theme.accent, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onOpenPalette).testTag("dock_palette"))
                Text("[DEV]", color = theme.secondary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onOpenDev).testTag("dock_dev"))
                Text("[THEMES]", color = theme.warning, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onOpenThemes).testTag("dock_themes"))
                Text("[CFG]", color = theme.textPrimary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onOpenSettings).testTag("dock_settings"))
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockActionIcon(Icons.Default.Apps, "Apps", dock.showLabels, theme.primary, "dock_apps", onOpenDrawer)
                DockActionIcon(Icons.Default.Terminal, "Palette", dock.showLabels, theme.accent, "dock_palette", onOpenPalette)
                DockActionIcon(Icons.Default.Dashboard, "Dev Hub", dock.showLabels, theme.secondary, "dock_dev", onOpenDev)
                DockActionIcon(Icons.Default.Palette, "Themes", dock.showLabels, theme.warning, "dock_themes", onOpenThemes)
                DockActionIcon(Icons.Default.Settings, "Settings", dock.showLabels, theme.textPrimary, "dock_settings", onOpenSettings)
            }
        }
    }
}

@Composable
private fun DockActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    showLabel: Boolean,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp).testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
        if (showLabel) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
        }
    }
}

@Composable
fun CommandPaletteOverlay(
    viewModel: LauncherViewModel,
    onDismiss: () -> Unit
) {
    val theme = LocalApexTheme.current
    var query by remember { mutableStateOf("") }
    val results = remember(query) { viewModel.searchPalette(query) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(14.dp),
            color = theme.surface,
            border = BorderStroke(1.5.dp, theme.primary)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("> ", color = theme.primary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = theme.textPrimary),
                        cursorBrush = SolidColor(theme.primary),
                        decorationBox = { inner ->
                            Box(Modifier.weight(1f)) {
                                if (query.isEmpty()) Text("Search apps, commands, tools, notes, tasks...", color = theme.textMuted, style = MaterialTheme.typography.bodyMedium)
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("command_palette_input")
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close command palette", tint = theme.textMuted)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(results, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(theme.elevatedSurface.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .clickable { viewModel.executePaletteItem(item) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = theme.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            ApexBadgeChip(item.category.label, color = theme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DecorativeStandbyOverlay(
    batteryPercent: Int,
    networkType: String,
    onDismiss: () -> Unit
) {
    val theme = LocalApexTheme.current
    val timeStr = rememberCurrentTimeText("HH:mm:ss")
    val dateStr = rememberCurrentTimeText("EEEE, dd MMMM yyyy")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("DECORATIVE STANDBY DISPLAY", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
            Text(timeStr, style = MaterialTheme.typography.displayLarge, color = theme.primary)
            Text(dateStr, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
            Spacer(Modifier.height(12.dp))
            Text("BATTERY $batteryPercent%  •  $networkType", style = MaterialTheme.typography.bodySmall, color = theme.success)
            Spacer(Modifier.height(24.dp))
            Text(
                "Not a replacement for Android's secure lock screen.\nTap anywhere to return to Apex Launcher.",
                style = MaterialTheme.typography.labelSmall,
                color = theme.textMuted
            )
        }
    }
}
