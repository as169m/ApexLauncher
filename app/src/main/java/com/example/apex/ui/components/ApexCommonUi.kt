package com.example.apex.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.apex.core.database.NoteEntity
import com.example.apex.core.database.TaskEntity
import com.example.apex.core.model.AppInfo
import com.example.apex.core.model.BuiltInWidgetType
import com.example.apex.core.model.IconShapeStyle
import com.example.apex.core.model.SystemSnapshot
import com.example.apex.core.model.WidgetStyle
import com.example.apex.core.systeminfo.SystemMonitorRepository
import com.example.apex.core.widgets.ApexWidgetHostManager
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.ui.viewmodel.TimerState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ApexPanelCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LocalApexTheme.current.border,
    alphaOverride: Float? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalApexTheme.current
    val shape = RoundedCornerShape(theme.cornerRadiusDp.dp)
    val bgAlpha = alphaOverride ?: theme.panelOpacity
    val clickableMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier

    Surface(
        modifier = clickableMod,
        shape = shape,
        color = theme.surface.copy(alpha = bgAlpha),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun ApexScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val theme = LocalApexTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.surface.copy(alpha = 0.94f))
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).testTag("nav_back_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back", tint = theme.primary)
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun ApexBadgeChip(
    text: String,
    color: Color = LocalApexTheme.current.primary,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val theme = LocalApexTheme.current
    val shape = RoundedCornerShape(8.dp)
    val bg = if (selected) color.copy(alpha = 0.22f) else theme.elevatedSurface.copy(alpha = 0.75f)
    val border = if (selected) color else theme.border
    val mod = if (onClick != null) modifier.clip(shape).clickable(onClick = onClick) else modifier

    Box(
        modifier = mod
            .background(bg, shape)
            .border(1.dp, border, shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) color else theme.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ApexAppIconTile(
    app: AppInfo,
    iconSize: Dp = 48.dp,
    shapeStyle: IconShapeStyle = IconShapeStyle.ROUNDED_SQUARE,
    showLabel: Boolean = true,
    notificationCount: Int = 0,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val theme = LocalApexTheme.current
    var bitmap by remember(app.packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(app.packageName) {
        bitmap = loadIcon(app.packageName)
    }

    val shape = when (shapeStyle) {
        IconShapeStyle.CIRCLE -> CircleShape
        else -> RoundedCornerShape(percent = shapeStyle.cornerPercent)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(6.dp)
            .testTag("app_tile_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            when (shapeStyle) {
                IconShapeStyle.TERMINAL_TEXT -> {
                    Box(
                        modifier = Modifier
                            .size(iconSize)
                            .background(theme.surface.copy(alpha = 0.85f), shape)
                            .border(1.dp, theme.primary.copy(alpha = 0.8f), shape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.displayLabel.take(2).uppercase(),
                            color = theme.primary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                else -> {
                    val monoFilter = if (shapeStyle == IconShapeStyle.MONOCHROME) {
                        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                    } else null
                    val borderMod = if (shapeStyle == IconShapeStyle.OUTLINE) {
                        Modifier.border(1.5.dp, theme.primary, shape)
                    } else {
                        Modifier.border(0.5.dp, theme.border.copy(alpha = 0.6f), shape)
                    }
                    Box(
                        modifier = Modifier
                            .size(iconSize)
                            .clip(shape)
                            .background(theme.elevatedSurface.copy(alpha = 0.6f))
                            .then(borderMod),
                        contentAlignment = Alignment.Center
                    ) {
                        val img = bitmap
                        if (img != null) {
                            Image(
                                bitmap = img,
                                contentDescription = app.displayLabel,
                                modifier = Modifier.fillMaxSize().padding(3.dp).clip(shape),
                                colorFilter = monoFilter
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = app.displayLabel,
                                tint = theme.primary,
                                modifier = Modifier.size(iconSize * 0.55f)
                            )
                        }
                    }
                }
            }
            if (notificationCount > 0) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(theme.error, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = notificationCount.coerceAtMost(9).toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.labelSmall,
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ApexMetricRing(
    label: String,
    valueText: String,
    fraction: Float,
    ringColor: Color,
    size: Dp = 84.dp
) {
    val theme = LocalApexTheme.current
    val clamped = fraction.coerceIn(0f, 1f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                drawArc(
                    color = theme.border.copy(alpha = 0.55f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = theme.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
    }
}

@Composable
fun rememberCurrentTimeText(pattern: String = "HH:mm:ss"): String {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    return remember(now, pattern) {
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now))
    }
}

@Composable
fun BuiltInWidgetCard(
    type: BuiltInWidgetType,
    style: WidgetStyle,
    snapshot: SystemSnapshot,
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    timerState: TimerState,
    onRemove: (() -> Unit)? = null,
    onNavigate: (String) -> Unit = {}
) {
    val theme = LocalApexTheme.current
    val timeStr = rememberCurrentTimeText("HH:mm")
    val secStr = rememberCurrentTimeText("ss")
    val dateStr = rememberCurrentTimeText("EEE, dd MMM yyyy")

    ApexPanelCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (style == WidgetStyle.CIRCULAR_HUD) theme.primary else theme.border,
        alphaOverride = if (style == WidgetStyle.GLASS_CARD) 0.68f else theme.panelOpacity
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (style == WidgetStyle.ASCII_BOX) "[ ${type.displayName.uppercase()} ]" else type.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = theme.primary
            )
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Remove widget", tint = theme.textMuted, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        when (type) {
            BuiltInWidgetType.DIGITAL_CLOCK -> {
                Text("$timeStr:$secStr", style = MaterialTheme.typography.displayMedium, color = theme.textPrimary)
                Text(dateStr, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
            }
            BuiltInWidgetType.BINARY_CLOCK -> {
                val parts = timeStr.split(":")
                val hr = parts.getOrNull(0)?.toIntOrNull() ?: 0
                val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
                Text("HR  ${hr.toString(2).padStart(6, '0')}", color = theme.primary, style = MaterialTheme.typography.titleMedium)
                Text("MIN ${min.toString(2).padStart(6, '0')}", color = theme.accent, style = MaterialTheme.typography.titleMedium)
                Text("$timeStr  •  $dateStr", color = theme.textMuted, style = MaterialTheme.typography.bodySmall)
            }
            BuiltInWidgetType.TERMINAL_CLOCK -> {
                Text("$ date +\"%H:%M:%S %a %d %b\"", color = theme.textMuted, style = MaterialTheme.typography.bodySmall)
                Text("$timeStr:$secStr  $dateStr", color = theme.success, style = MaterialTheme.typography.titleLarge)
            }
            BuiltInWidgetType.BATTERY_TELEMETRY -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${snapshot.batteryPercent}%", style = MaterialTheme.typography.headlineMedium, color = theme.success)
                    Column {
                        Text("${snapshot.powerSource} • ${snapshot.batteryTempC}°C", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        Text("${snapshot.batteryVoltageMv} mV • Health: ${snapshot.batteryHealth}", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                    }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { snapshot.batteryPercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = theme.success,
                    trackColor = theme.border
                )
            }
            BuiltInWidgetType.MEMORY_STORAGE -> {
                val ram = "${SystemMonitorRepository.formatBytes(snapshot.usedRamBytes)} / ${SystemMonitorRepository.formatBytes(snapshot.totalRamBytes)}"
                val sto = "${SystemMonitorRepository.formatBytes(snapshot.usedStorageBytes)} / ${SystemMonitorRepository.formatBytes(snapshot.totalStorageBytes)}"
                Text("RAM: $ram", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                LinearProgressIndicator(
                    progress = { snapshot.ramUsageFraction },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = theme.primary, trackColor = theme.border
                )
                Text("STO: $sto", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                LinearProgressIndicator(
                    progress = { snapshot.storageUsageFraction },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = theme.secondary, trackColor = theme.border
                )
            }
            BuiltInWidgetType.NETWORK_STATUS -> {
                Text("${snapshot.networkType}${if (snapshot.isVpnActive) " [VPN]" else ""}", style = MaterialTheme.typography.titleMedium, color = theme.primary)
                Text("Local IP: ${snapshot.localIp} • Internet: ${if (snapshot.hasInternet) "OK" else "Offline"}", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
            }
            BuiltInWidgetType.UPTIME_CARD -> {
                Text("UPTIME ${snapshot.uptimeFormatted}", style = MaterialTheme.typography.titleLarge, color = theme.accent)
                Text("Thermal: ${snapshot.thermalStatus} • ${snapshot.cpuCores} CPU cores", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
            }
            BuiltInWidgetType.DAILY_TASKS -> {
                val open = tasks.filter { !it.isCompleted }.take(3)
                if (open.isEmpty()) {
                    Text("No open tasks. Tap to add.", style = MaterialTheme.typography.bodySmall, color = theme.textMuted, modifier = Modifier.clickable { onNavigate("productivity_hub") })
                } else {
                    open.forEach { t ->
                        Text("• [${t.priority.take(1)}] ${t.title}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            BuiltInWidgetType.QUICK_NOTES -> {
                val recent = notes.filter { !it.isPrivate }.take(2)
                if (recent.isEmpty()) {
                    Text("No notes yet. Tap to open Notes.", style = MaterialTheme.typography.bodySmall, color = theme.textMuted, modifier = Modifier.clickable { onNavigate("productivity_hub") })
                } else {
                    recent.forEach { n ->
                        Text("${n.title}: ${n.content.take(40)}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            BuiltInWidgetType.FOCUS_TIMER -> {
                val mins = timerState.remainingSeconds / 60
                val secs = timerState.remainingSeconds % 60
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigate("focus_mode") },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(String.format("%02d:%02d", mins, secs), style = MaterialTheme.typography.headlineMedium, color = theme.warning)
                    Text(if (timerState.isRunning) "RUNNING" else "PAUSED", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                }
            }
            BuiltInWidgetType.FAVORITE_APPS, BuiltInWidgetType.DEV_SHORTCUTS -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApexBadgeChip("Toolbox", theme.primary, onClick = { onNavigate("dev_toolbox") })
                    ApexBadgeChip("API Client", theme.secondary, onClick = { onNavigate("api_client") })
                    ApexBadgeChip("SysMon", theme.success, onClick = { onNavigate("system_monitor") })
                }
            }
        }
    }
}

@Composable
fun AndroidHostWidgetCard(
    appWidgetId: Int,
    label: String,
    widgetHostManager: ApexWidgetHostManager,
    onRemove: () -> Unit
) {
    val theme = LocalApexTheme.current
    ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Widget: $label", style = MaterialTheme.typography.labelSmall, color = theme.primary)
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Remove Android widget", tint = theme.textMuted, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(150.dp),
            factory = { ctx ->
                widgetHostManager.createHostView(appWidgetId) ?: android.widget.TextView(ctx).apply {
                    text = "Widget unavailable or uninstalled"
                    setTextColor(android.graphics.Color.LTGRAY)
                }
            }
        )
    }
}
