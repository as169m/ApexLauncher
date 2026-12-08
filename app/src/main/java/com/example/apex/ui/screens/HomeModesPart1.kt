package com.example.apex.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apex.core.model.AppCategory
import com.example.apex.core.model.AppInfo
import com.example.apex.core.model.IconShapeStyle
import com.example.apex.core.model.LauncherNotificationItem
import com.example.apex.core.model.SystemSnapshot
import com.example.apex.core.model.TerminalLine
import com.example.apex.core.model.TerminalLineType
import com.example.apex.core.model.UserIdentityConfig
import com.example.apex.core.systeminfo.SystemMonitorRepository
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.ui.components.ApexAppIconTile
import com.example.apex.ui.components.ApexBadgeChip
import com.example.apex.ui.components.ApexMetricRing
import com.example.apex.ui.components.ApexPanelCard
import com.example.apex.ui.components.rememberCurrentTimeText
import com.example.apex.ui.viewmodel.LauncherViewModel

// MODE 1: Linux Terminal Home
@Composable
fun LinuxTerminalHomeMode(
    viewModel: LauncherViewModel,
    identity: UserIdentityConfig,
    snapshot: SystemSnapshot,
    lines: List<TerminalLine>,
    apps: List<AppInfo>,
    onNavigate: (String) -> Unit
) {
    val theme = LocalApexTheme.current
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val suggestions = remember(input, apps) { viewModel.getTerminalSuggestions(input) }
    val prompt = identity.promptFormat.format(identity.username, identity.hostname)

    val cursorAlpha by rememberInfiniteTransition(label = "cursor").animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "blink"
    )

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Real hardware telemetry header
        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("${identity.displayName} • ${identity.title}", style = MaterialTheme.typography.labelLarge, color = theme.primary)
                    Text(
                        "BAT ${snapshot.batteryPercent}%  |  RAM ${(snapshot.ramUsageFraction * 100).toInt()}%  |  ${snapshot.networkType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textMuted
                    )
                }
                IconButton(
                    onClick = {
                        val allText = lines.joinToString("\n") { it.text }
                        clipboard.setText(AnnotatedString(allText))
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy terminal output", tint = theme.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Terminal output console
        ApexPanelCard(modifier = Modifier.fillMaxWidth().weight(1f), borderColor = theme.primary.copy(alpha = 0.45f)) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(lines, key = { it.id }) { line ->
                    val color = when (line.type) {
                        TerminalLineType.COMMAND -> theme.primary
                        TerminalLineType.SUCCESS -> theme.success
                        TerminalLineType.WARNING -> theme.warning
                        TerminalLineType.ERROR -> theme.error
                        TerminalLineType.SYSTEM_HEADER -> theme.accent
                        TerminalLineType.INFO -> theme.secondary
                        TerminalLineType.OUTPUT -> theme.textPrimary
                    }
                    Text(text = line.text, style = MaterialTheme.typography.bodySmall, color = color)
                }
            }
        }

        // Autocomplete suggestions row
        if (suggestions.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(suggestions) { sug ->
                    ApexBadgeChip(
                        text = sug,
                        color = theme.accent,
                        onClick = {
                            if (sug.contains(" ") || !input.contains(" ")) {
                                input = sug
                            } else {
                                input = sug
                            }
                        }
                    )
                }
            }
        }

        // Quick command shortcuts
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("status", "apps --favorites", "sysinfo", "theme list", "help", "clear").forEach { quick ->
                ApexBadgeChip(
                    text = quick,
                    color = theme.primary,
                    onClick = { viewModel.executeTerminalCommand(quick) }
                )
            }
        }

        // Interactive command input bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = theme.surface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, theme.primary)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "$prompt ", style = MaterialTheme.typography.bodySmall, color = theme.success, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = theme.textPrimary),
                        cursorBrush = SolidColor(theme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            viewModel.executeTerminalCommand(input)
                            input = ""
                        }),
                        modifier = Modifier.fillMaxWidth().testTag("terminal_command_input")
                    )
                    if (input.isEmpty()) {
                        Text(
                            text = "█ type command...",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textMuted.copy(alpha = cursorAlpha)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        viewModel.executeTerminalCommand(input)
                        input = ""
                    },
                    modifier = Modifier.size(40.dp).testTag("terminal_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Execute command", tint = theme.primary)
                }
            }
        }
    }
}

// MODE 2: VS Code Workspace Home
@Composable
fun VsCodeWorkspaceHomeMode(
    viewModel: LauncherViewModel,
    apps: List<AppInfo>,
    snapshot: SystemSnapshot,
    lines: List<TerminalLine>,
    onNavigate: (String) -> Unit
) {
    val theme = LocalApexTheme.current
    var activeTab by remember { mutableStateOf("EXPLORER") }
    var searchFilter by remember { mutableStateOf("") }
    var miniCmd by remember { mutableStateOf("") }
    val expandedCategories = remember { mutableStateMapOf<AppCategory, Boolean>() }
    val grouped = remember(apps, searchFilter) {
        apps.filter { !it.isHidden && (searchFilter.isBlank() || it.displayLabel.contains(searchFilter, true)) }
            .groupBy { it.category }
            .toList()
            .sortedByDescending { it.second.size }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
        // Editor Workspace Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.surface.copy(alpha = 0.92f), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("EXPLORER" to "apps.tree", "DEV" to "dev_tools.kt", "TERMINAL" to "shell.sh").forEach { (id, tabName) ->
                ApexBadgeChip(
                    text = tabName,
                    color = theme.primary,
                    selected = activeTab == id,
                    onClick = { activeTab = id }
                )
            }
        }

        // Main IDE Split: Activity Bar + Workspace Content
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            // Left Activity Bar
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .background(theme.elevatedSurface.copy(alpha = 0.92f))
                    .border(0.5.dp, theme.border),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                IconButton(onClick = { activeTab = "EXPLORER" }) {
                    Icon(Icons.Default.Folder, contentDescription = "Explorer", tint = if (activeTab == "EXPLORER") theme.primary else theme.textMuted)
                }
                IconButton(onClick = { viewModel.setCommandPaletteVisible(true) }) {
                    Icon(Icons.Default.Search, contentDescription = "Command Palette", tint = theme.textMuted)
                }
                IconButton(onClick = { onNavigate("dev_toolbox") }) {
                    Icon(Icons.Default.Build, contentDescription = "Developer Toolbox", tint = theme.textMuted)
                }
                IconButton(onClick = { activeTab = "TERMINAL" }) {
                    Icon(Icons.Default.Terminal, contentDescription = "Terminal Panel", tint = if (activeTab == "TERMINAL") theme.primary else theme.textMuted)
                }
                IconButton(onClick = { onNavigate("widgets_hub") }) {
                    Icon(Icons.Default.Widgets, contentDescription = "Widgets", tint = theme.textMuted)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onNavigate("settings_hub") }) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = theme.textMuted)
                }
            }

            // Active Editor Pane
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(theme.surface.copy(alpha = 0.88f))
                    .padding(10.dp)
            ) {
                when (activeTab) {
                    "EXPLORER" -> {
                        Text("EXPLORER — INSTALLED APPS (${apps.count { !it.isHidden }})", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                        Spacer(Modifier.height(6.dp))
                        BasicTextField(
                            value = searchFilter,
                            onValueChange = { searchFilter = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = theme.textPrimary),
                            cursorBrush = SolidColor(theme.primary),
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(theme.elevatedSurface, RoundedCornerShape(6.dp))
                                        .border(1.dp, theme.border, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    if (searchFilter.isEmpty()) Text("Filter tree...", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                                    inner()
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            grouped.forEach { (cat, catApps) ->
                                val expanded = expandedCategories[cat] ?: (cat == AppCategory.DEVELOPMENT || cat == AppCategory.COMMUNICATION || searchFilter.isNotBlank())
                                item(key = "cat_${cat.name}") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandedCategories[cat] = !expanded }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (expanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                            contentDescription = "Toggle category",
                                            tint = Color(cat.colorHex),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${cat.displayName} (${catApps.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color(cat.colorHex)
                                        )
                                    }
                                }
                                if (expanded) {
                                    items(catApps, key = { "tree_${it.packageName}" }) { app ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.launchApp(app) }
                                                .padding(start = 24.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("├── ", color = theme.textMuted, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                text = app.displayLabel,
                                                color = theme.textPrimary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (app.isFavorite) Text("★", color = theme.warning, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "DEV" -> {
                        Text("DEVELOPER SHORTCUTS", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                        Spacer(Modifier.height(8.dp))
                        val shortcuts = listOf(
                            "Developer Dashboard & Projects" to "dev_dashboard",
                            "Offline Developer Toolbox" to "dev_toolbox",
                            "OkHttp API Testing Client" to "api_client",
                            "Network Diagnostics & TLS" to "network_utils",
                            "Real-Time System Monitor" to "system_monitor",
                            "Notes, Tasks & Timers" to "productivity_hub",
                            "Custom Commands & Macros" to "macros_editor"
                        )
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(shortcuts) { (title, route) ->
                                ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(route) }) {
                                    Text(title, style = MaterialTheme.typography.titleMedium, color = theme.primary)
                                }
                            }
                        }
                    }
                    else -> {
                        Text("INTEGRATED TERMINAL", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                        Spacer(Modifier.height(6.dp))
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            items(lines.takeLast(30), key = { it.id }) { l ->
                                Text(l.text, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(
                                value = miniCmd,
                                onValueChange = { miniCmd = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = theme.textPrimary),
                                cursorBrush = SolidColor(theme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    viewModel.executeTerminalCommand(miniCmd)
                                    miniCmd = ""
                                }),
                                modifier = Modifier
                                    .weight(1f)
                                    .background(theme.elevatedSurface, RoundedCornerShape(6.dp))
                                    .border(1.dp, theme.primary, RoundedCornerShape(6.dp))
                                    .padding(8.dp)
                            )
                            IconButton(onClick = { viewModel.executeTerminalCommand(miniCmd); miniCmd = "" }) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run", tint = theme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Bottom VS Code Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.primary, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("main*  |  ${snapshot.networkType}", style = MaterialTheme.typography.labelSmall, color = Color.Black, fontWeight = FontWeight.Bold)
            Text("BAT ${snapshot.batteryPercent}%  •  RAM ${(snapshot.ramUsageFraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

// MODE 3: Cyberpunk HUD Home
@Composable
fun CyberpunkHudHomeMode(
    viewModel: LauncherViewModel,
    snapshot: SystemSnapshot,
    apps: List<AppInfo>,
    notifications: List<LauncherNotificationItem>,
    onNavigate: (String) -> Unit
) {
    val theme = LocalApexTheme.current
    val clockStr = rememberCurrentTimeText("HH:mm:ss")
    val dateStr = rememberCurrentTimeText("EEEE • dd MMM yyyy")
    val favApps = remember(apps) {
        val favs = apps.filter { it.isFavorite && !it.isHidden }
        if (favs.size >= 4) favs.take(8) else apps.filter { !it.isHidden }.take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.primary) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(clockStr, style = MaterialTheme.typography.displayLarge, color = theme.primary)
                        Text(dateStr.uppercase(), style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = theme.secondary.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, theme.secondary),
                        modifier = Modifier.clickable { onNavigate("notifications_center") }
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = theme.secondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${notifications.size}", style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
                        }
                    }
                }
            }
        }

        item {
            ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.accent.copy(alpha = 0.65f)) {
                Text("REAL-TIME HARDWARE TELEMETRY", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ApexMetricRing("BATTERY", "${snapshot.batteryPercent}%", snapshot.batteryPercent / 100f, theme.success)
                    ApexMetricRing("MEMORY", "${(snapshot.ramUsageFraction * 100).toInt()}%", snapshot.ramUsageFraction, theme.primary)
                    ApexMetricRing("STORAGE", "${(snapshot.storageUsageFraction * 100).toInt()}%", snapshot.storageUsageFraction, theme.secondary)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "NET: ${snapshot.networkType} (${snapshot.localIp})  •  UPTIME: ${snapshot.uptimeFormatted}  •  THERMAL: ${snapshot.thermalStatus}",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textMuted
                )
            }
        }

        item {
            ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                Text("NEURAL LAUNCH DECK", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                Spacer(Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxWidth().height(176.dp),
                    userScrollEnabled = false
                ) {
                    items(favApps, key = { it.packageName }) { app ->
                        ApexAppIconTile(
                            app = app,
                            iconSize = 46.dp,
                            shapeStyle = IconShapeStyle.OUTLINE,
                            loadIcon = { viewModel.loadAppIcon(it) },
                            onClick = { viewModel.launchApp(app) }
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ApexBadgeChip("SysMon", theme.primary, onClick = { onNavigate("system_monitor") }, modifier = Modifier.weight(1f))
                ApexBadgeChip("API Client", theme.secondary, onClick = { onNavigate("api_client") }, modifier = Modifier.weight(1f))
                ApexBadgeChip("Toolbox", theme.accent, onClick = { onNavigate("dev_toolbox") }, modifier = Modifier.weight(1f))
            }
        }
    }
}

// MODE 4: Matrix Terminal Home
@Composable
fun MatrixTerminalHomeMode(
    viewModel: LauncherViewModel,
    snapshot: SystemSnapshot,
    apps: List<AppInfo>,
    onNavigate: (String) -> Unit
) {
    val theme = LocalApexTheme.current
    val clockStr = rememberCurrentTimeText("HH:mm:ss")
    var quickCmd by remember { mutableStateOf("") }
    val pinned = remember(apps) {
        val favs = apps.filter { it.isFavorite && !it.isHidden }
        if (favs.isNotEmpty()) favs.take(12) else apps.filter { !it.isHidden }.take(12)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ApexPanelCard(modifier = Modifier.fillMaxWidth(), alphaOverride = 0.55f, borderColor = Color(0xFF00FF41)) {
            Text("MATRIX TERMINAL // $clockStr", style = MaterialTheme.typography.titleLarge, color = Color(0xFF00FF41))
            Text(
                "NODE: ${snapshot.model} • IP: ${snapshot.localIp} • BAT: ${snapshot.batteryPercent}% • RAM: ${SystemMonitorRepository.formatBytes(snapshot.availRamBytes)} free",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF00FF41).copy(alpha = 0.8f)
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(pinned, key = { it.packageName }) { app ->
                ApexAppIconTile(
                    app = app,
                    iconSize = 48.dp,
                    shapeStyle = IconShapeStyle.TERMINAL_TEXT,
                    loadIcon = { viewModel.loadAppIcon(it) },
                    onClick = { viewModel.launchApp(app) }
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, Color(0xFF00FF41))
        ) {
            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("> ", color = Color(0xFF00FF41), fontWeight = FontWeight.Bold)
                BasicTextField(
                    value = quickCmd,
                    onValueChange = { quickCmd = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF00FF41)),
                    cursorBrush = SolidColor(Color(0xFF00FF41)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        viewModel.executeTerminalCommand(quickCmd)
                        quickCmd = ""
                    }),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.executeTerminalCommand(quickCmd); quickCmd = "" }) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Execute", tint = Color(0xFF00FF41))
                }
            }
        }
    }
}
