package com.example.apex.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apex.core.database.WorkspaceEntity
import com.example.apex.core.model.AnimationType
import com.example.apex.core.model.DockPosition
import com.example.apex.core.model.FontChoice
import com.example.apex.core.model.GestureAction
import com.example.apex.core.model.GestureType
import com.example.apex.core.model.IconShapeStyle
import com.example.apex.core.model.LauncherMode
import com.example.apex.core.model.PerformanceMode
import com.example.apex.core.model.TerminalPromptFormat
import com.example.apex.core.model.WallpaperPreset
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.ui.components.ApexBadgeChip
import com.example.apex.ui.components.ApexPanelCard
import com.example.apex.ui.components.ApexScreenTopBar
import com.example.apex.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.launch

// 1. Workspace Manager & Editor
@Composable
fun WorkspaceManagerScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val workspaces by viewModel.workspaces.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "Workspace Profiles",
            subtitle = "Independent launcher configurations (not separate OS accounts)",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showCreate = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Create workspace", tint = theme.primary)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(workspaces, key = { it.id }) { ws ->
                val active = ws.id == prefs.activeWorkspaceId
                ApexPanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (active) theme.primary else theme.border,
                    onClick = { viewModel.applyWorkspace(ws) }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ws.name, style = MaterialTheme.typography.titleMedium, color = if (active) theme.primary else theme.textPrimary)
                            Text(ws.description, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                            Text("Mode: ${LauncherMode.fromId(ws.modeId).shortLabel} • Theme: ${ws.themeId} • Schedule: ${ws.scheduleHint}", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                        }
                        if (!ws.isBuiltIn) {
                            IconButton(onClick = { viewModel.deleteWorkspace(ws.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete workspace", tint = theme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var mode by remember { mutableStateOf(LauncherMode.LINUX_TERMINAL) }
        var schedule by remember { mutableStateOf("Manual") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = theme.surface,
            title = { Text("New Workspace Profile", color = theme.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Workspace Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Schedule Hint (e.g. Weekdays 9-5)") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LauncherMode.entries.forEach { m ->
                            ApexBadgeChip(m.shortLabel, theme.primary, selected = mode == m, onClick = { mode = m })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveWorkspace(
                            WorkspaceEntity(
                                id = "ws_custom_${System.currentTimeMillis() % 100000}",
                                name = name.trim(),
                                description = desc.trim().ifBlank { "Custom launcher workspace" },
                                modeId = mode.id,
                                themeId = prefs.activeThemeId,
                                wallpaperPresetId = prefs.wallpaper.preset.id,
                                animationTypeId = prefs.wallpaper.animationType.id,
                                dockPosition = prefs.dock.position.name,
                                scheduleHint = schedule.trim(),
                                isBuiltIn = false
                            )
                        )
                    }
                    showCreate = false
                }) { Text("Create", color = theme.primary) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel", color = theme.textMuted) } }
        )
    }
}

// 2. Home Screen Layout & Icon Style Editor
@Composable
fun HomeEditorScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val grid = prefs.grid
    var folderName by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "Home Screen & Icon Editor",
            subtitle = "Grid density, icon pack styles & folders",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("GRID GEOMETRY", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text("Columns: ${grid.columns}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Slider(value = grid.columns.toFloat(), onValueChange = { viewModel.updateGrid(grid.copy(columns = it.toInt())) }, valueRange = 3f..6f, steps = 2)
                    Text("Rows: ${grid.rows}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Slider(value = grid.rows.toFloat(), onValueChange = { viewModel.updateGrid(grid.copy(rows = it.toInt())) }, valueRange = 3f..7f, steps = 3)
                    Text("Icon Size: ${grid.iconSizeDp}dp", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Slider(value = grid.iconSizeDp.toFloat(), onValueChange = { viewModel.updateGrid(grid.copy(iconSizeDp = it.toInt())) }, valueRange = 38f..68f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show App Labels", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                        Switch(checked = grid.showLabels, onCheckedChange = { viewModel.updateGrid(grid.copy(showLabels = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Lock Home Layout", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                        Switch(checked = grid.locked, onCheckedChange = { viewModel.updateGrid(grid.copy(locked = it)) })
                    }
                }
            }

            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("ICON PACK & SHAPE STYLE", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconShapeStyle.entries.forEach { st ->
                            ApexBadgeChip(st.displayName, theme.accent, selected = grid.iconShape == st, onClick = { viewModel.updateGrid(grid.copy(iconShape = st)) })
                        }
                    }
                }
            }

            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("CREATE QUICK APP FOLDER ON CLASSIC GRID", style = MaterialTheme.typography.labelSmall, color = theme.success)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder Name (e.g. Dev Tools)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (folderName.isNotBlank()) {
                                val topPkgs = apps.filter { !it.isHidden }.take(6).map { it.packageName }
                                viewModel.addFolderToHome(folderName.trim(), topPkgs)
                                folderName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
                    ) {
                        Text("Create Folder with Top Apps", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// 3. Comprehensive Settings, Privacy, Backup & Diagnostics Hub
@Composable
fun SettingsHubScreen(
    viewModel: LauncherViewModel,
    initialSection: String = "GENERAL",
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val isDefault by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
    val snapshot by viewModel.systemSnapshot.collectAsStateWithLifecycle()
    val logs by viewModel.diagnosticLogs.collectAsStateWithLifecycle()

    var section by remember { mutableStateOf(initialSection) }
    var backupPassword by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refreshSystemAndApps()
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val content = viewModel.buildBackupJson(backupPassword.takeIf { it.isNotBlank() })
                    context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    backupStatus = "Exported JSON backup successfully${if (backupPassword.isNotBlank()) " (AES-256-GCM encrypted)" else ""}."
                }.onFailure {
                    backupStatus = "Export failed: ${it.message}"
                }
            }
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val bytes = viewModel.buildBackupZip(backupPassword.takeIf { it.isNotBlank() })
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                }.onSuccess {
                    backupStatus = "Exported ZIP backup archive successfully."
                }.onFailure {
                    backupStatus = "ZIP export failed: ${it.message}"
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (raw != null) {
                    val res = viewModel.restoreBackupJson(raw, backupPassword.takeIf { it.isNotBlank() })
                    backupStatus = res.fold(
                        onSuccess = { s -> "Restored! Notes:${s.notesCount} Tasks:${s.tasksCount} Projects:${s.projectsCount} Themes:${s.themesCount} Integrity:${if (s.integrityValid) "VERIFIED" else "WARN"}" },
                        onFailure = { "Restore failed: ${it.message}" }
                    )
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "Apex Settings & Studio",
            subtitle = "Default Home, Gestures, Identity, Privacy, Backup & Diagnostics",
            onBack = onBack
        )

        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "GENERAL" to "General",
                "GESTURES" to "Gestures & Dock",
                "IDENTITY" to "Identity",
                "PRIVACY" to "Privacy",
                "BACKUP" to "Backup/Restore",
                "PERMS" to "Permissions & Diag"
            ).forEach { (id, label) ->
                ApexBadgeChip(label, theme.primary, selected = section == id, onClick = { section = id })
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (section) {
                "GENERAL" -> {
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("DEFAULT ANDROID HOME LAUNCHER", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(if (isDefault) "Active Default Launcher" else "Not set as default Home app", style = MaterialTheme.typography.titleMedium, color = if (isDefault) theme.success else theme.warning)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { roleLauncher.launch(viewModel.container.defaultLauncher.createRequestDefaultLauncherIntent()) }, colors = ButtonDefaults.buttonColors(containerColor = theme.primary)) {
                                    Text("Set Default Home", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { viewModel.container.defaultLauncher.openHomeSettings() }) {
                                    Text("System Home Settings", color = theme.textPrimary)
                                }
                            }
                        }
                    }
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("STUDIOS & SHORTCUTS", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ApexBadgeChip("Themes", theme.primary, onClick = { onNavigate("theme_studio") })
                                ApexBadgeChip("Wallpapers", theme.accent, onClick = { onNavigate("wallpaper_studio") })
                                ApexBadgeChip("Workspaces", theme.secondary, onClick = { onNavigate("workspace_manager") })
                                ApexBadgeChip("Home Editor", theme.success, onClick = { onNavigate("home_editor") })
                                ApexBadgeChip("Usage Stats", theme.warning, onClick = { onNavigate("usage_stats") })
                            }
                        }
                    }
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("TYPOGRAPHY & PERFORMANCE", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FontChoice.entries.forEach { fc ->
                                    ApexBadgeChip(fc.displayName, theme.primary, selected = prefs.fontChoice == fc, onClick = { viewModel.setFontChoice(fc) })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Font Scale: ${String.format("%.2fx", prefs.fontScale)}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            Slider(value = prefs.fontScale, onValueChange = { viewModel.setFontScale(it) }, valueRange = 0.85f..1.35f)
                            Spacer(Modifier.height(6.dp))
                            Text("Performance Mode", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                            Spacer(Modifier.height(4.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PerformanceMode.entries.forEach { pm ->
                                    ApexBadgeChip(pm.displayName, theme.accent, selected = prefs.performanceMode == pm, onClick = { viewModel.setPerformanceMode(pm) })
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Reduced Motion", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                Switch(checked = prefs.reducedMotion, onCheckedChange = { viewModel.setReducedMotion(it) })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Launcher Startup Boot Sequence", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                Switch(checked = prefs.bootAnimationEnabled, onCheckedChange = { viewModel.setBootAnimationEnabled(it) })
                            }
                        }
                    }
                }
                "GESTURES" -> {
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("DOCK CONFIGURATION", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockPosition.entries.forEach { pos ->
                                    ApexBadgeChip(pos.displayName, theme.primary, selected = prefs.dock.position == pos, onClick = { viewModel.updateDock(prefs.dock.copy(position = pos)) })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Show Dock Labels", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                Switch(checked = prefs.dock.showLabels, onCheckedChange = { viewModel.updateDock(prefs.dock.copy(showLabels = it)) })
                            }
                            Text("Dock Transparency: ${(prefs.dock.transparency * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            Slider(value = prefs.dock.transparency, onValueChange = { viewModel.updateDock(prefs.dock.copy(transparency = it)) }, valueRange = 0.45f..0.98f)
                        }
                    }
                    items(GestureType.entries) { gType ->
                        val currentAction = prefs.gestures[gType] ?: GestureAction.NONE
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text(gType.displayName, style = MaterialTheme.typography.titleMedium, color = theme.primary)
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GestureAction.entries.forEach { act ->
                                    ApexBadgeChip(act.displayName, theme.accent, selected = currentAction == act, onClick = { viewModel.setGesture(gType, act) })
                                }
                            }
                        }
                    }
                }
                "IDENTITY" -> {
                    item {
                        val id = prefs.identity
                        var display by remember(id) { mutableStateOf(id.displayName) }
                        var user by remember(id) { mutableStateOf(id.username) }
                        var host by remember(id) { mutableStateOf(id.hostname) }
                        var title by remember(id) { mutableStateOf(id.title) }
                        var promptFmt by remember(id) { mutableStateOf(id.promptFormat) }

                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("DEVELOPER IDENTITY & TERMINAL PROMPT", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                            Text("Preview: ${promptFmt.format(user, host)} _", style = MaterialTheme.typography.titleMedium, color = theme.success)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = display, onValueChange = { display = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Hostname") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Developer Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TerminalPromptFormat.entries.forEach { fmt ->
                                    ApexBadgeChip(fmt.preview, theme.accent, selected = promptFmt == fmt, onClick = { promptFmt = fmt })
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    viewModel.updateIdentity(
                                        id.copy(
                                            displayName = display.ifBlank { "Developer" },
                                            username = user.ifBlank { "developer" },
                                            hostname = host.ifBlank { "apex" },
                                            title = title.ifBlank { "Software Architect" },
                                            promptFormat = promptFmt
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
                            ) {
                                Text("Save Identity", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                "PRIVACY" -> {
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.warning) {
                            Text("PRIVACY SCOPE NOTICE", style = MaterialTheme.typography.labelSmall, color = theme.warning)
                            Text(
                                "Launcher-level app hiding and PIN protection hide apps only inside Apex Launcher views. They remain installed and accessible via Android Settings or notifications.",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textPrimary
                            )
                        }
                    }
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Screenshot Protection (FLAG_SECURE)", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                Switch(checked = prefs.screenshotProtection, onCheckedChange = { viewModel.setScreenshotProtection(it) })
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = pinInput, onValueChange = { pinInput = it }, label = { Text("Set/Update Launcher Privacy PIN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            Button(onClick = { viewModel.setPrivacyPin(pinInput); pinInput = "" }, colors = ButtonDefaults.buttonColors(containerColor = theme.primary)) {
                                Text("Save PIN Hash", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    val hiddenApps = apps.filter { it.isHidden }
                    item { Text("HIDDEN APPS (${hiddenApps.size})", style = MaterialTheme.typography.labelSmall, color = theme.textMuted) }
                    items(hiddenApps, key = { it.packageName }) { app ->
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(app.displayLabel, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                TextButton(onClick = { viewModel.setHidden(app.packageName, false) }) {
                                    Text("Unhide", color = theme.primary)
                                }
                            }
                        }
                    }
                }
                "BACKUP" -> {
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("LOCAL ENCRYPTED BACKUP & RESTORE (SAF)", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                            Text("Exports notes, tasks, projects, bookmarks, custom themes, macros, and aliases. Private notes and API secrets are never exported in plaintext.", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = backupPassword,
                                onValueChange = { backupPassword = it },
                                label = { Text("Optional AES-256-GCM Password") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { exportJsonLauncher.launch("apex_backup.json") }, colors = ButtonDefaults.buttonColors(containerColor = theme.primary), modifier = Modifier.weight(1f)) {
                                    Text("Export JSON", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { exportZipLauncher.launch("apex_backup.zip") }, modifier = Modifier.weight(1f)) {
                                    Text("Export ZIP", color = theme.primary)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/*")) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Import & Verify Backup JSON", color = theme.accent)
                            }
                            if (backupStatus.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(backupStatus, style = MaterialTheme.typography.bodySmall, color = theme.success)
                            }
                        }
                    }
                }
                "PERMS" -> {
                    item {
                        val notifOk = viewModel.container.systemMonitor.isNotificationListenerEnabled()
                        val usageOk = viewModel.container.systemMonitor.hasUsageStatsPermission()
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("PERMISSION & ACCESS DASHBOARD", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                            Spacer(Modifier.height(6.dp))
                            Text("• Default Home Role: ${if (isDefault) "Granted" else "Optional"}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            Text("• Notification Access: ${if (notifOk) "Granted" else "Not Granted"}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            Text("• Usage Access: ${if (usageOk) "Granted" else "Not Granted"}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            Text("• Media Picking: Zero-permission Android Photo Picker", style = MaterialTheme.typography.bodySmall, color = theme.success)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.container.systemMonitor.openNotificationListenerSettings() }) { Text("Notif Access", color = theme.primary) }
                                OutlinedButton(onClick = { viewModel.container.systemMonitor.openUsageAccessSettings() }) { Text("Usage Access", color = theme.accent) }
                            }
                        }
                    }
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("DIAGNOSTICS & ABOUT", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                            Text("Apex Launcher – Developer Edition v1.0", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                            Text("Discovered Apps: ${apps.size} • Device: ${snapshot.manufacturer} ${snapshot.model} • Android ${snapshot.androidVersion}", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                            Text("Offline-first architecture • Zero root required • OEM compatible", style = MaterialTheme.typography.labelSmall, color = theme.success)
                        }
                    }
                    items(logs.take(10), key = { it.id }) { log ->
                        Text("[${log.level}/${log.tag}] ${log.message}", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                    }
                }
            }
        }
    }
}
