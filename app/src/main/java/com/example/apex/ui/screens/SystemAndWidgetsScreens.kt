package com.example.apex.ui.screens

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apex.core.model.BuiltInWidgetType
import com.example.apex.core.model.WidgetStyle
import com.example.apex.core.systeminfo.SystemMonitorRepository
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.services.NotificationBridge
import com.example.apex.ui.components.AndroidHostWidgetCard
import com.example.apex.ui.components.ApexBadgeChip
import com.example.apex.ui.components.ApexMetricRing
import com.example.apex.ui.components.ApexPanelCard
import com.example.apex.ui.components.ApexScreenTopBar
import com.example.apex.ui.viewmodel.LauncherViewModel
import java.util.concurrent.TimeUnit

// 1. Real-Time System Monitoring Dashboard
@Composable
fun SystemMonitorScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val s by viewModel.systemSnapshot.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "System Monitor",
            subtitle = "Real Android API telemetry • Zero fabricated metrics",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ApexMetricRing("BATTERY", "${s.batteryPercent}%", s.batteryPercent / 100f, theme.success)
                        ApexMetricRing("RAM", "${(s.ramUsageFraction * 100).toInt()}%", s.ramUsageFraction, theme.primary)
                        ApexMetricRing("STORAGE", "${(s.storageUsageFraction * 100).toInt()}%", s.storageUsageFraction, theme.secondary)
                    }
                }
            }
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("DEVICE & OS", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                    Spacer(Modifier.height(6.dp))
                    MetricRow("Device", "${s.manufacturer} ${s.model}")
                    MetricRow("Android", "${s.androidVersion} (API ${s.sdkInt})")
                    MetricRow("Security Patch", s.securityPatch)
                    MetricRow("Uptime", s.uptimeFormatted)
                    MetricRow("Display", "${s.screenResolution} • ${s.screenDensityDpi}dpi • ${s.refreshRateHz.toInt()}Hz")
                }
            }
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("BATTERY & POWER", style = MaterialTheme.typography.labelSmall, color = theme.success)
                    Spacer(Modifier.height(6.dp))
                    MetricRow("Level & Source", "${s.batteryPercent}% (${s.powerSource})")
                    MetricRow("Temperature", "${s.batteryTempC} °C")
                    MetricRow("Voltage", "${s.batteryVoltageMv} mV")
                    MetricRow("Health", s.batteryHealth)
                    MetricRow("Battery Saver", if (s.isBatterySaver) "Enabled" else "Off")
                }
            }
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("MEMORY & STORAGE", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                    Spacer(Modifier.height(6.dp))
                    MetricRow("Total / Used RAM", "${SystemMonitorRepository.formatBytes(s.totalRamBytes)} / ${SystemMonitorRepository.formatBytes(s.usedRamBytes)}")
                    MetricRow("Available RAM", SystemMonitorRepository.formatBytes(s.availRamBytes))
                    MetricRow("Launcher Heap", "${s.appMemoryMb} MB")
                    MetricRow("Internal Storage", "${SystemMonitorRepository.formatBytes(s.usedStorageBytes)} / ${SystemMonitorRepository.formatBytes(s.totalStorageBytes)}")
                }
            }
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("PROCESSOR & RESTRICTED METRICS", style = MaterialTheme.typography.labelSmall, color = theme.warning)
                    Spacer(Modifier.height(6.dp))
                    MetricRow("CPU ABIs", s.cpuAbis)
                    MetricRow("Processor Cores", "${s.cpuCores}")
                    MetricRow("Thermal Status", s.thermalStatus)
                    MetricRow("Per-Core CPU % / GPU Temp", "Restricted by Android SELinux")
                    MetricRow("System Process List", "Unsupported for third-party apps")
                }
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    val theme = LocalApexTheme.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
        Text(value, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
    }
}

// 2. Built-In & Real Android AppWidgetHost Hub
@Composable
fun WidgetsHubScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val context = LocalContext.current
    val widgetHost = viewModel.container.widgetHost
    val boundWidgets by viewModel.widgetInstances.collectAsStateWithLifecycle()
    val providers = remember { widgetHost.getInstalledProviders() }

    var selectedStyle by remember { mutableStateOf(WidgetStyle.GLASS_CARD) }
    var pendingWidgetId by remember { mutableIntStateOf(-1) }
    var pendingProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

    val bindLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val p = pendingProvider
        if (result.resultCode == android.app.Activity.RESULT_OK && pendingWidgetId != -1 && p != null) {
            viewModel.saveThirdPartyWidget(
                appWidgetId = pendingWidgetId,
                providerComponent = p.provider.flattenToShortString(),
                label = p.loadLabel(context.packageManager)
            )
        } else if (pendingWidgetId != -1) {
            widgetHost.deleteWidgetId(pendingWidgetId)
        }
        pendingWidgetId = -1
        pendingProvider = null
    }

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "Widgets & AppWidgetHost",
            subtitle = "Built-in telemetry widgets + real Android widgets",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("BUILT-IN WIDGET STYLE", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WidgetStyle.entries.forEach { st ->
                        ApexBadgeChip(st.displayName, theme.primary, selected = selectedStyle == st, onClick = { selectedStyle = st })
                    }
                }
            }

            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("ADD BUILT-IN SYSTEM WIDGETS TO CLASSIC GRID", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                    Spacer(Modifier.height(8.dp))
                    BuiltInWidgetType.entries.chunked(2).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { type ->
                                OutlinedButton(
                                    onClick = { viewModel.addBuiltInWidget(type, selectedStyle) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+ ${type.displayName}", style = MaterialTheme.typography.labelSmall, color = theme.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            if (boundWidgets.isNotEmpty()) {
                item { Text("ACTIVE HOSTED ANDROID WIDGETS (${boundWidgets.size})", style = MaterialTheme.typography.labelLarge, color = theme.success) }
                items(boundWidgets, key = { it.appWidgetId }) { w ->
                    AndroidHostWidgetCard(
                        appWidgetId = w.appWidgetId,
                        label = w.label,
                        widgetHostManager = widgetHost,
                        onRemove = { viewModel.removeThirdPartyWidget(w.appWidgetId) }
                    )
                }
            }

            item {
                Text("AVAILABLE ANDROID WIDGET PROVIDERS (${providers.size})", style = MaterialTheme.typography.labelLarge, color = theme.primary)
            }

            items(providers.take(30), key = { it.provider.flattenToShortString() }) { info ->
                val label = remember(info) { info.loadLabel(context.packageManager) }
                ApexPanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val id = widgetHost.allocateWidgetId()
                        if (widgetHost.bindIfAllowed(id, info)) {
                            viewModel.saveThirdPartyWidget(id, info.provider.flattenToShortString(), label)
                        } else {
                            pendingWidgetId = id
                            pendingProvider = info
                            bindLauncher.launch(widgetHost.createBindIntent(id, info))
                        }
                    }
                ) {
                    Text(label, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                    Text("${info.provider.packageName} • Tap to bind via AppWidgetManager", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                }
            }
        }
    }
}

// 3. Notification Center Dashboard
@Composable
fun NotificationsCenterScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val isEnabled = remember { viewModel.container.systemMonitor.isNotificationListenerEnabled() }

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "Notification Dashboard",
            subtitle = "Optional summary (does not replace system shade)",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Sensitive Previews & OTPs", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                            Text("Redacts message previews and financial codes by default.", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                        }
                        Switch(checked = prefs.hideNotificationPreviews, onCheckedChange = { viewModel.setHideNotificationPreviews(it) })
                    }
                    if (!isEnabled) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.container.systemMonitor.openNotificationListenerSettings() },
                            colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
                        ) {
                            Text("Grant Notification Access", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (notifications.isEmpty()) {
                item {
                    ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (isEnabled) "No active notifications right now." else "Notification Access is optional. Grant access above to display live counts and redacted summaries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textMuted
                        )
                    }
                }
            } else {
                items(notifications, key = { it.key }) { item ->
                    ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.appName} • ${item.category}", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                Text(item.preview, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                            }
                            if (item.isClearable) {
                                IconButton(onClick = { NotificationBridge.dismiss(item.key) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss notification", tint = theme.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 4. App Usage Dashboard
@Composable
fun UsageStatsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val stats by viewModel.usageStats.collectAsStateWithLifecycle()
    val hasAccess = remember { viewModel.container.systemMonitor.hasUsageStatsPermission() }
    var days by remember { mutableIntStateOf(1) }

    LaunchedEffect(days, hasAccess) {
        if (hasAccess) viewModel.refreshUsageStats(days)
    }

    val totalMs = remember(stats) { stats.sumOf { it.totalTimeMs }.coerceAtLeast(1L) }

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "App Usage Dashboard",
            subtitle = "Android UsageStatsManager (estimated foreground time)",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!hasAccess) {
                item {
                    ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = theme.warning) {
                        Text("Usage Access Required", style = MaterialTheme.typography.titleMedium, color = theme.warning)
                        Spacer(Modifier.height(4.dp))
                        Text("Grant optional Usage Access in Android Settings to view daily and weekly foreground screen estimates.", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.container.systemMonitor.openUsageAccessSettings() },
                            colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
                        ) {
                            Text("Open Usage Access Settings", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApexBadgeChip("Today (24h)", theme.primary, selected = days == 1, onClick = { days = 1 })
                        ApexBadgeChip("Weekly (7d)", theme.primary, selected = days == 7, onClick = { days = 7 })
                    }
                }
                item {
                    val hrs = TimeUnit.MILLISECONDS.toHours(totalMs)
                    val mins = TimeUnit.MILLISECONDS.toMinutes(totalMs) % 60
                    ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                        Text("ESTIMATED SCREEN TIME", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                        Text("${hrs}h ${mins}m", style = MaterialTheme.typography.displayMedium, color = theme.textPrimary)
                    }
                }
                items(stats, key = { it.packageName }) { item ->
                    val mins = TimeUnit.MILLISECONDS.toMinutes(item.totalTimeMs)
                    val frac = (item.totalTimeMs.toFloat() / totalMs.toFloat()).coerceIn(0.02f, 1f)
                    ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.appLabel, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                            Text("${mins}m • ${item.category.displayName}", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = Color(item.category.colorHex),
                            trackColor = theme.border
                        )
                    }
                }
            }
        }
    }
}

// 5. Focus Mode
@Composable
fun FocusModeScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val timer by viewModel.timerState.collectAsStateWithLifecycle()
    val sessions by viewModel.focusSessions.collectAsStateWithLifecycle()

    val allowed = remember(prefs.focusAllowedPackagesCsv) {
        prefs.focusAllowedPackagesCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    Column(modifier = Modifier.fillMaxSize().background(theme.background).navigationBarsPadding()) {
        ApexScreenTopBar(
            title = "Focus Mode",
            subtitle = "Launcher-level distraction filter & Pomodoro timer",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = if (prefs.focusModeActive) theme.warning else theme.border) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Distraction-Free Home", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                            Text("Switches Minimal Home to show only your selected focus apps (does not block system-wide).", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                        }
                        Switch(checked = prefs.focusModeActive, onCheckedChange = { viewModel.toggleFocusMode(it, allowed) })
                    }
                }
            }

            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    val m = timer.remainingSeconds / 60
                    val s = timer.remainingSeconds % 60
                    Text("POMODORO FOCUS TIMER", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(String.format("%02d:%02d", m, s), style = MaterialTheme.typography.displayLarge, color = theme.warning)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.startTimer("Deep Focus 25m", 25) }, colors = ButtonDefaults.buttonColors(containerColor = theme.primary)) {
                            Text("25m Focus", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { viewModel.startTimer("Short Break", 5) }) {
                            Text("5m Break", color = theme.accent)
                        }
                        OutlinedButton(onClick = { viewModel.toggleTimerPause() }) {
                            Text(if (timer.isRunning) "Pause" else "Resume", color = theme.textPrimary)
                        }
                    }
                }
            }

            item {
                Text("ALLOWED FOCUS APPS (${allowed.size} SELECTED)", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
            }

            items(apps.filter { !it.isHidden }.take(25), key = { it.packageName }) { app ->
                val checked = app.packageName in allowed
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = if (checked) allowed - app.packageName else allowed + app.packageName
                            viewModel.toggleFocusMode(prefs.focusModeActive, next)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = {
                        val next = if (it) allowed + app.packageName else allowed - app.packageName
                        viewModel.toggleFocusMode(prefs.focusModeActive, next)
                    })
                    Spacer(Modifier.width(8.dp))
                    Text(app.displayLabel, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                }
            }

            if (sessions.isNotEmpty()) {
                item { Text("COMPLETED FOCUS SESSIONS (${sessions.size})", style = MaterialTheme.typography.labelSmall, color = theme.success) }
            }
        }
    }
}
