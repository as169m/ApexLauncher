package com.example.apex.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.apex.core.database.HomeItemEntity
import com.example.apex.core.database.NoteEntity
import com.example.apex.core.database.ProjectEntity
import com.example.apex.core.database.TaskEntity
import com.example.apex.core.database.WidgetInstanceEntity
import com.example.apex.core.model.AppCategory
import com.example.apex.core.model.AppInfo
import com.example.apex.core.model.BuiltInWidgetType
import com.example.apex.core.model.HomeGridConfig
import com.example.apex.core.model.LauncherNotificationItem
import com.example.apex.core.model.SystemSnapshot
import com.example.apex.core.model.WidgetStyle
import com.example.apex.core.systeminfo.SystemMonitorRepository
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.ui.components.AndroidHostWidgetCard
import com.example.apex.ui.components.ApexAppIconTile
import com.example.apex.ui.components.ApexBadgeChip
import com.example.apex.ui.components.ApexPanelCard
import com.example.apex.ui.components.BuiltInWidgetCard
import com.example.apex.ui.components.rememberCurrentTimeText
import com.example.apex.ui.viewmodel.LauncherViewModel
import com.example.apex.ui.viewmodel.TimerState

// MODE 5: Minimal Developer Home
@Composable
fun MinimalDeveloperHomeMode(
    viewModel: LauncherViewModel,
    apps: List<AppInfo>,
    notifications: List<LauncherNotificationItem>,
    focusActive: Boolean,
    allowedFocusPackages: Set<String>
) {
    val theme = LocalApexTheme.current
    val clockStr = rememberCurrentTimeText("HH:mm")
    val dateStr = rememberCurrentTimeText("EEEE, dd MMM")
    val notifCounts = remember(notifications) { notifications.groupingBy { it.packageName }.eachCount() }

    val displayApps = remember(apps, focusActive, allowedFocusPackages) {
        val visible = apps.filter { !it.isHidden }
        val filtered = if (focusActive && allowedFocusPackages.isNotEmpty()) {
            visible.filter { it.packageName in allowedFocusPackages }
        } else {
            val favs = visible.filter { it.isFavorite }
            if (favs.isNotEmpty()) favs else visible.take(10)
        }
        filtered.take(12)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Text(clockStr, style = MaterialTheme.typography.displayLarge, color = theme.textPrimary)
        Text(dateStr, style = MaterialTheme.typography.bodyMedium, color = theme.textMuted)
        if (focusActive) {
            Spacer(Modifier.height(6.dp))
            ApexBadgeChip("FOCUS MODE ACTIVE", color = theme.warning)
        }
        Spacer(Modifier.height(24.dp))

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(displayApps, key = { it.packageName }) { app ->
                val count = notifCounts[app.packageName] ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.launchApp(app) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = theme.textPrimary
                    )
                    if (count > 0) {
                        Text("[$count]", style = MaterialTheme.typography.labelLarge, color = theme.primary)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().clickable { viewModel.setCommandPaletteVisible(true) },
            shape = RoundedCornerShape(10.dp),
            color = theme.surface.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, theme.border)
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, contentDescription = "Fast app search", tint = theme.textMuted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Search apps or commands...", style = MaterialTheme.typography.bodyMedium, color = theme.textMuted)
            }
        }
    }
}

// MODE 6: Professional Workstation Home
@Composable
fun ProfessionalWorkstationHomeMode(
    viewModel: LauncherViewModel,
    snapshot: SystemSnapshot,
    apps: List<AppInfo>,
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    projects: List<ProjectEntity>,
    onNavigate: (String) -> Unit
) {
    val theme = LocalApexTheme.current
    val dateStr = rememberCurrentTimeText("EEEE, MMM dd • HH:mm")
    val workApps = remember(apps) {
        apps.filter {
            !it.isHidden && it.category in setOf(
                AppCategory.DEVELOPMENT, AppCategory.PRODUCTIVITY, AppCategory.BUSINESS, AppCategory.COMMUNICATION
            )
        }.take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.primary.copy(alpha = 0.6f)) {
                Text("WORKSTATION BRIEFING", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                Spacer(Modifier.height(4.dp))
                Text(dateStr, style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${tasks.count { !it.isCompleted }} open tasks  •  ${projects.size} projects  •  BAT ${snapshot.batteryPercent}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textMuted
                )
            }
        }

        item {
            ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("WORK & ENGINEERING APPS", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                    Text("All Apps", style = MaterialTheme.typography.labelSmall, color = theme.accent, modifier = Modifier.clickable { onNavigate("app_drawer") })
                }
                Spacer(Modifier.height(8.dp))
                val displayed = if (workApps.isNotEmpty()) workApps else apps.filter { !it.isHidden }.take(8)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxWidth().height(168.dp),
                    userScrollEnabled = false
                ) {
                    items(displayed, key = { it.packageName }) { app ->
                        ApexAppIconTile(
                            app = app,
                            iconSize = 44.dp,
                            loadIcon = { viewModel.loadAppIcon(it) },
                            onClick = { viewModel.launchApp(app) }
                        )
                    }
                }
            }
        }

        item {
            ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate("productivity_hub") }) {
                Text("TODAY'S TASKS", style = MaterialTheme.typography.labelSmall, color = theme.warning)
                Spacer(Modifier.height(6.dp))
                val open = tasks.filter { !it.isCompleted }.take(4)
                if (open.isEmpty()) {
                    Text("Inbox clear! Tap to add tasks or notes.", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                } else {
                    open.forEach { t ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleTaskCompleted(t) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (t.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = "Toggle task",
                                tint = theme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(t.title, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            ApexPanelCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate("dev_dashboard") }) {
                Text("ACTIVE PROJECTS & QUICK NOTES", style = MaterialTheme.typography.labelSmall, color = theme.success)
                Spacer(Modifier.height(6.dp))
                if (projects.isEmpty() && notes.isEmpty()) {
                    Text("Add projects in Developer Dashboard or quick notes via Terminal.", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                } else {
                    projects.take(2).forEach { p ->
                        Text("▸ ${p.name} [${p.status}] — ${p.techStack}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    }
                    notes.filter { !it.isPrivate }.take(2).forEach { n ->
                        Text("✎ ${n.title}", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                    }
                }
            }
        }
    }
}

// MODE 7: Classic Grid Home (Multi-Page + Folders + Built-In & Real Android AppWidgets)
@Composable
fun ClassicGridHomeMode(
    viewModel: LauncherViewModel,
    grid: HomeGridConfig,
    snapshot: SystemSnapshot,
    apps: List<AppInfo>,
    homeItems: List<HomeItemEntity>,
    widgetInstances: List<WidgetInstanceEntity>,
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    timerState: TimerState,
    notifications: List<LauncherNotificationItem>,
    onNavigate: (String) -> Unit
) {
    val theme = LocalApexTheme.current
    val pagerState = rememberPagerState(pageCount = { 2 })
    val notifCounts = remember(notifications) { notifications.groupingBy { it.packageName }.eachCount() }
    var openFolder by remember { mutableStateOf<HomeItemEntity?>(null) }

    val page0Apps = remember(apps, homeItems) {
        val customPkgs = homeItems.filter { it.itemType == "APP" && it.pageIndex == 0 }.mapNotNull { it.packageName }
        if (customPkgs.isNotEmpty()) {
            customPkgs.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
        } else {
            apps.filter { !it.isHidden }.take(grid.columns * 3)
        }
    }
    val folders = remember(homeItems) { homeItems.filter { it.itemType == "FOLDER" } }
    val builtInWidgets = remember(homeItems) { homeItems.filter { it.itemType == "BUILTIN_WIDGET" } }

    Column(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            if (page == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        BuiltInWidgetCard(
                            type = BuiltInWidgetType.DIGITAL_CLOCK,
                            style = WidgetStyle.GLASS_CARD,
                            snapshot = snapshot,
                            tasks = tasks,
                            notes = notes,
                            timerState = timerState,
                            onNavigate = onNavigate
                        )
                    }
                    if (folders.isNotEmpty()) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                folders.forEach { folder ->
                                    ApexPanelCard(
                                        modifier = Modifier.width(104.dp),
                                        onClick = { openFolder = folder }
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = folder.label, tint = theme.primary, modifier = Modifier.size(28.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text(folder.label, style = MaterialTheme.typography.labelSmall, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(grid.columns),
                            modifier = Modifier.fillMaxWidth().height(290.dp),
                            userScrollEnabled = false
                        ) {
                            items(page0Apps, key = { it.packageName }) { app ->
                                ApexAppIconTile(
                                    app = app,
                                    iconSize = grid.iconSizeDp.dp,
                                    shapeStyle = grid.iconShape,
                                    showLabel = grid.showLabels,
                                    notificationCount = notifCounts[app.packageName] ?: 0,
                                    loadIcon = { viewModel.loadAppIcon(it) },
                                    onClick = { viewModel.launchApp(app) }
                                )
                            }
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ApexBadgeChip("Edit Grid & Folders", theme.primary, onClick = { onNavigate("home_editor") }, modifier = Modifier.weight(1f))
                            ApexBadgeChip("Widgets (${widgetInstances.size + builtInWidgets.size})", theme.accent, onClick = { onNavigate("widgets_hub") }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Page 2: Widgets & Productivity Canvas
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("WIDGETS PAGE", style = MaterialTheme.typography.labelLarge, color = theme.primary)
                            ApexBadgeChip("+ Add Widget", theme.accent, onClick = { onNavigate("widgets_hub") })
                        }
                    }
                    if (builtInWidgets.isEmpty() && widgetInstances.isEmpty()) {
                        item {
                            BuiltInWidgetCard(BuiltInWidgetType.MEMORY_STORAGE, WidgetStyle.GLASS_CARD, snapshot, tasks, notes, timerState, onNavigate = onNavigate)
                        }
                        item {
                            BuiltInWidgetCard(BuiltInWidgetType.BATTERY_TELEMETRY, WidgetStyle.GLASS_CARD, snapshot, tasks, notes, timerState, onNavigate = onNavigate)
                        }
                    } else {
                        items(builtInWidgets, key = { "bw_${it.id}" }) { w ->
                            val type = BuiltInWidgetType.entries.firstOrNull { it.name == w.widgetType } ?: BuiltInWidgetType.DIGITAL_CLOCK
                            val style = WidgetStyle.entries.firstOrNull { it.name == w.widgetStyle } ?: WidgetStyle.GLASS_CARD
                            BuiltInWidgetCard(
                                type = type,
                                style = style,
                                snapshot = snapshot,
                                tasks = tasks,
                                notes = notes,
                                timerState = timerState,
                                onRemove = { viewModel.removeHomeItem(w.id) },
                                onNavigate = onNavigate
                            )
                        }
                        items(widgetInstances, key = { "aw_${it.appWidgetId}" }) { inst ->
                            AndroidHostWidgetCard(
                                appWidgetId = inst.appWidgetId,
                                label = inst.label,
                                widgetHostManager = viewModel.container.widgetHost,
                                onRemove = { viewModel.removeThirdPartyWidget(inst.appWidgetId) }
                            )
                        }
                    }
                }
            }
        }

        // Page dots indicator
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(2) { idx ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (pagerState.currentPage == idx) 8.dp else 6.dp)
                        .background(if (pagerState.currentPage == idx) theme.primary else theme.textMuted.copy(alpha = 0.4f), CircleShape)
                )
            }
        }
    }

    openFolder?.let { folder ->
        val folderApps = folder.folderPackagesCsv.split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
        AlertDialog(
            onDismissRequest = { openFolder = null },
            containerColor = theme.surface,
            title = { Text(folder.label, color = theme.primary) },
            text = {
                if (folderApps.isEmpty()) {
                    Text("Folder is empty. Add apps in Home Screen Editor.", color = theme.textMuted)
                } else {
                    LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.height(180.dp)) {
                        items(folderApps, key = { it.packageName }) { app ->
                            ApexAppIconTile(
                                app = app,
                                iconSize = 44.dp,
                                loadIcon = { viewModel.loadAppIcon(it) },
                                onClick = { openFolder = null; viewModel.launchApp(app) }
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { openFolder = null }) { Text("Close", color = theme.primary) } }
        )
    }
}

// MODE 8: Cybersecurity Operations Center (SOC) Home — strictly real device telemetry + honest disclaimer
@Composable
fun CybersecuritySocHomeMode(
    viewModel: LauncherViewModel,
    snapshot: SystemSnapshot,
    apps: List<AppInfo>,
    onNavigate: (String) -> Unit
) {
    val theme = LocalApexTheme.current
    val secApps = remember(apps) {
        apps.filter { !it.isHidden && (it.category == AppCategory.CYBERSECURITY || it.category == AppCategory.NETWORKING || it.category == AppCategory.DEVELOPMENT) }.take(6)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.primary) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = "SOC dashboard", tint = theme.primary)
                    Column {
                        Text("SOC TELEMETRY VIEW", style = MaterialTheme.typography.titleMedium, color = theme.primary)
                        Text(
                            "Real Android device & transport state (visual SOC styling; no fabricated threat detection)",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textMuted
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ApexPanelCard(modifier = Modifier.weight(1f), borderColor = if (snapshot.isVpnActive) theme.success else theme.warning) {
                    Text("VPN TRANSPORT", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                    Text(
                        if (snapshot.isVpnActive) "ACTIVE" else "INACTIVE",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (snapshot.isVpnActive) theme.success else theme.warning
                    )
                    Text(snapshot.networkType, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                }
                ApexPanelCard(modifier = Modifier.weight(1f)) {
                    Text("SECURITY PATCH", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                    Text(snapshot.securityPatch, style = MaterialTheme.typography.titleMedium, color = theme.primary)
                    Text("Android ${snapshot.androidVersion} (API ${snapshot.sdkInt})", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                }
            }
        }

        item {
            ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                Text("LOCAL NETWORK & RUNTIME", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                Spacer(Modifier.height(6.dp))
                Text("Local IPv4   : ${snapshot.localIp}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                Text("Internet Cap : ${if (snapshot.hasInternet) "Validated" else "Offline"}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                Text("App RX / TX  : ${SystemMonitorRepository.formatBytes(snapshot.rxBytes)} / ${SystemMonitorRepository.formatBytes(snapshot.txBytes)}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                Text("Thermal      : ${snapshot.thermalStatus} • Battery ${snapshot.batteryPercent}% (${snapshot.batteryHealth})", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ApexBadgeChip("Network Diag", theme.primary, onClick = { onNavigate("network_utils") }, modifier = Modifier.weight(1f))
                ApexBadgeChip("Permissions", theme.warning, onClick = { onNavigate("settings_permissions") }, modifier = Modifier.weight(1f))
                ApexBadgeChip("Crypto Tools", theme.success, onClick = { onNavigate("dev_toolbox") }, modifier = Modifier.weight(1f))
            }
        }

        if (secApps.isNotEmpty()) {
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("SECURITY & DEV TOOLS ON DEVICE", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                    Spacer(Modifier.height(6.dp))
                    secApps.forEach { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.launchApp(app) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = theme.success, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(app.displayLabel, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary, modifier = Modifier.weight(1f))
                            Text(app.category.displayName, style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                        }
                    }
                }
            }
        }
    }
}
