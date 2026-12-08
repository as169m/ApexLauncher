package com.example.apex.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddHome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apex.core.model.AppCategory
import com.example.apex.core.model.AppDrawerStyle
import com.example.apex.core.model.AppInfo
import com.example.apex.core.model.AppSortOrder
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.ui.components.ApexAppIconTile
import com.example.apex.ui.components.ApexBadgeChip
import com.example.apex.ui.components.ApexPanelCard
import com.example.apex.ui.components.ApexScreenTopBar
import com.example.apex.ui.viewmodel.LauncherViewModel

@Composable
fun AppDrawerScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val allApps by viewModel.apps.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val notifCounts = remember(notifications) { notifications.groupingBy { it.packageName }.eachCount() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var showHidden by remember { mutableStateOf(false) }
    var inspectedApp by remember { mutableStateOf<AppInfo?>(null) }

    val filteredApps = remember(allApps, searchQuery, selectedCategory, showHidden, prefs.drawerSortOrder, prefs.drawerStyle) {
        val base = allApps.filter { app ->
            (showHidden || !app.isHidden) &&
                (selectedCategory == null || app.category == selectedCategory) &&
                (searchQuery.isBlank() ||
                    app.displayLabel.contains(searchQuery, true) ||
                    app.packageName.contains(searchQuery, true) ||
                    app.category.displayName.contains(searchQuery, true))
        }
        val modeFiltered = when (prefs.drawerStyle) {
            AppDrawerStyle.RECENT -> base.sortedByDescending { it.lastLaunchedAt }
            AppDrawerStyle.FREQUENT -> base.sortedByDescending { it.launchCount }
            else -> when (prefs.drawerSortOrder) {
                AppSortOrder.NAME_ASC -> base.sortedBy { it.displayLabel.lowercase() }
                AppSortOrder.INSTALL_DATE -> base.sortedByDescending { it.firstInstallTime }
                AppSortOrder.LAST_UPDATE -> base.sortedByDescending { it.lastUpdateTime }
                AppSortOrder.FREQUENCY -> base.sortedByDescending { it.launchCount }
                AppSortOrder.RECENT -> base.sortedByDescending { it.lastLaunchedAt }
            }
        }
        modeFiltered
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .navigationBarsPadding()
    ) {
        ApexScreenTopBar(
            title = "Application Drawer",
            subtitle = "${filteredApps.size} apps • Long-press any app to customize",
            onBack = onBack,
            actions = {
                ApexBadgeChip(
                    text = if (showHidden) "Showing Hidden" else "Hidden",
                    color = theme.warning,
                    selected = showHidden,
                    onClick = { showHidden = !showHidden }
                )
            }
        )

        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text("Search installed apps, packages, categories...", color = theme.textMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = theme.primary) },
                modifier = Modifier.fillMaxWidth().testTag("drawer_search_input")
            )

            // Layout Style Selector
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppDrawerStyle.entries.forEach { style ->
                    ApexBadgeChip(
                        text = style.displayName,
                        color = theme.primary,
                        selected = prefs.drawerStyle == style,
                        onClick = { viewModel.setDrawerStyle(style) }
                    )
                }
            }

            // Sort & Category Filter Row
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppSortOrder.entries.forEach { sort ->
                    ApexBadgeChip(
                        text = "Sort: ${sort.displayName}",
                        color = theme.secondary,
                        selected = prefs.drawerSortOrder == sort,
                        onClick = { viewModel.setDrawerSort(sort) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ApexBadgeChip("All", theme.accent, selected = selectedCategory == null, onClick = { selectedCategory = null })
                val presentCats = remember(allApps) { allApps.map { it.category }.distinct().sortedBy { it.displayName } }
                presentCats.forEach { cat ->
                    ApexBadgeChip(
                        text = cat.displayName,
                        color = Color(cat.colorHex),
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                    )
                }
            }
        }

        // Main App Drawer Content by Selected Style
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp)) {
            if (filteredApps.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No matching applications found.", color = theme.textMuted)
                }
            } else {
                when (prefs.drawerStyle) {
                    AppDrawerStyle.GRID, AppDrawerStyle.RECENT, AppDrawerStyle.FREQUENT -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(prefs.grid.columns),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                ApexAppIconTile(
                                    app = app,
                                    iconSize = prefs.grid.iconSizeDp.dp,
                                    shapeStyle = prefs.grid.iconShape,
                                    notificationCount = notifCounts[app.packageName] ?: 0,
                                    loadIcon = { viewModel.loadAppIcon(it) },
                                    onClick = { viewModel.launchApp(app) },
                                    onLongClick = { inspectedApp = app }
                                )
                            }
                        }
                    }
                    AppDrawerStyle.TERMINAL_LIST, AppDrawerStyle.COMPACT_TEXT -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(theme.surface.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                        .clickable { viewModel.launchApp(app) }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (prefs.drawerStyle == AppDrawerStyle.TERMINAL_LIST) "./${app.displayLabel.lowercase().replace(" ", "_")}" else app.displayLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (prefs.drawerStyle == AppDrawerStyle.TERMINAL_LIST) theme.success else theme.textPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("[${app.category.displayName}]", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                                    IconButton(onClick = { inspectedApp = app }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Info, contentDescription = "App actions", tint = theme.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    AppDrawerStyle.CATEGORIZED_CARDS, AppDrawerStyle.IDE_EXPLORER -> {
                        val grouped = remember(filteredApps) { filteredApps.groupBy { it.category }.toList().sortedBy { it.first.displayName } }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(grouped, key = { it.first.name }) { (cat, list) ->
                                ApexPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = Color(cat.colorHex).copy(alpha = 0.6f)) {
                                    Text("${cat.displayName} (${list.size})", style = MaterialTheme.typography.titleMedium, color = Color(cat.colorHex))
                                    Spacer(Modifier.height(6.dp))
                                    list.forEach { app ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.launchApp(app) }
                                                .padding(vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("├── ${app.displayLabel}", color = theme.textPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { inspectedApp = app }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Default.Info, contentDescription = "Details", tint = theme.textMuted, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    AppDrawerStyle.ALPHABETICAL_LIST -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable { viewModel.launchApp(app) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = theme.surface,
                                    border = BorderStroke(1.dp, theme.border)
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.displayLabel, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                            Text("${app.packageName} • v${app.versionName.ifBlank { "1.0" }}", style = MaterialTheme.typography.labelSmall, color = theme.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { viewModel.toggleFavorite(app.packageName) }) {
                                            Icon(
                                                if (app.isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
                                                contentDescription = "Favorite",
                                                tint = if (app.isFavorite) theme.warning else theme.textMuted
                                            )
                                        }
                                        IconButton(onClick = { inspectedApp = app }) {
                                            Icon(Icons.Default.Info, contentDescription = "Inspect", tint = theme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedApp?.let { app ->
        AppInspectorDialog(
            app = app,
            viewModel = viewModel,
            onDismiss = { inspectedApp = null }
        )
    }
}

@Composable
private fun AppInspectorDialog(
    app: AppInfo,
    viewModel: LauncherViewModel,
    onDismiss: () -> Unit
) {
    val theme = LocalApexTheme.current
    var renameText by remember(app.packageName) { mutableStateOf(app.customLabel ?: app.label) }
    var chosenCategory by remember(app.packageName) { mutableStateOf(app.category) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.surface,
        title = {
            Column {
                Text(app.displayLabel, color = theme.primary)
                Text("${app.packageName} • v${app.versionName.ifBlank { "?" }}", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Custom Launcher Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Manual Category (overrides auto-classification):", style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppCategory.entries.forEach { cat ->
                        ApexBadgeChip(
                            text = cat.displayName,
                            color = Color(cat.colorHex),
                            selected = chosenCategory == cat,
                            onClick = {
                                chosenCategory = cat
                                viewModel.setManualCategory(app.packageName, cat)
                            }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = { viewModel.toggleFavorite(app.packageName); onDismiss() }) {
                        Icon(if (app.isFavorite) Icons.Default.Star else Icons.Default.StarOutline, contentDescription = "Toggle favorite", tint = theme.warning)
                    }
                    IconButton(onClick = { viewModel.addAppToHome(app); onDismiss() }) {
                        Icon(Icons.Default.AddHome, contentDescription = "Pin to Home", tint = theme.primary)
                    }
                    IconButton(onClick = { viewModel.setHidden(app.packageName, !app.isHidden); onDismiss() }) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = "Hide/Unhide", tint = theme.secondary)
                    }
                    IconButton(onClick = { viewModel.setPrivate(app.packageName, !app.isPrivate); onDismiss() }) {
                        Icon(Icons.Default.Lock, contentDescription = "Private Folder", tint = theme.accent)
                    }
                    IconButton(onClick = { viewModel.openAppInfo(app.packageName); onDismiss() }) {
                        Icon(Icons.Default.Info, contentDescription = "Android App Info", tint = theme.textPrimary)
                    }
                    IconButton(onClick = { viewModel.uninstallApp(app.packageName); onDismiss() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Uninstall App", tint = theme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                viewModel.setCustomLabel(app.packageName, if (renameText == app.label) null else renameText)
                onDismiss()
            }) { Text("Save", color = theme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = theme.textMuted) }
        }
    )
}
