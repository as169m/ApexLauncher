package com.example.apex.ui.screens

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apex.core.model.AnimationType
import com.example.apex.core.model.ApexThemeConfig
import com.example.apex.core.model.FontChoice
import com.example.apex.core.model.WallpaperPreset
import com.example.apex.engine.animation.ApexWallpaperBackground
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.engine.theme.ThemeRegistry
import com.example.apex.services.ApexLiveWallpaperService
import com.example.apex.ui.components.ApexBadgeChip
import com.example.apex.ui.components.ApexPanelCard
import com.example.apex.ui.components.ApexScreenTopBar
import com.example.apex.ui.viewmodel.LauncherViewModel

@Composable
fun ThemeStudioScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val activeTheme = LocalApexTheme.current
    val customThemes by viewModel.customThemes.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var tab by remember { mutableStateOf("GALLERY") }

    // Theme Designer live state
    var editName by remember(activeTheme.id) { mutableStateOf("${activeTheme.name} Custom") }
    var bgHex by remember(activeTheme.id) { mutableStateOf(ThemeRegistry.formatHex(activeTheme.backgroundHex)) }
    var surfHex by remember(activeTheme.id) { mutableStateOf(ThemeRegistry.formatHex(activeTheme.surfaceHex)) }
    var priHex by remember(activeTheme.id) { mutableStateOf(ThemeRegistry.formatHex(activeTheme.primaryHex)) }
    var secHex by remember(activeTheme.id) { mutableStateOf(ThemeRegistry.formatHex(activeTheme.secondaryHex)) }
    var accHex by remember(activeTheme.id) { mutableStateOf(ThemeRegistry.formatHex(activeTheme.accentHex)) }
    var cornerRadius by remember(activeTheme.id) { mutableIntStateOf(activeTheme.cornerRadiusDp) }
    var opacity by remember(activeTheme.id) { mutableFloatStateOf(activeTheme.panelOpacity) }
    var fontChoice by remember(activeTheme.id) { mutableStateOf(activeTheme.fontChoice) }
    var importJson by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(activeTheme.background)
            .navigationBarsPadding()
    ) {
        ApexScreenTopBar(
            title = "Theme Engine & Studio",
            subtitle = "${ThemeRegistry.builtInThemes.size} built-in • ${customThemes.size} custom",
            onBack = onBack
        )

        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("GALLERY" to "Theme Gallery", "DESIGNER" to "Theme Designer", "JSON" to "Import / Export").forEach { (id, label) ->
                ApexBadgeChip(label, activeTheme.primary, selected = tab == id, onClick = { tab = id })
            }
        }

        when (tab) {
            "GALLERY" -> {
                val allThemes = customThemes + ThemeRegistry.builtInThemes
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allThemes, key = { it.id }) { t ->
                        val selected = t.id == activeTheme.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setTheme(t.id) }
                                .testTag("theme_item_${t.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = t.surface,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) t.primary else t.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.name, style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                                    Text(
                                        "${if (t.isBuiltIn) "Built-in" else "Custom"} • ${t.recommendedAnimation.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = t.textMuted
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(18.dp).background(t.background, CircleShape))
                                    Box(Modifier.size(18.dp).background(t.primary, CircleShape))
                                    Box(Modifier.size(18.dp).background(t.secondary, CircleShape))
                                    Box(Modifier.size(18.dp).background(t.accent, CircleShape))
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
            "DESIGNER" -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        val previewPrimary = runCatching { Color(ThemeRegistry.parseHexColor(priHex)) }.getOrDefault(activeTheme.primary)
                        val previewBg = runCatching { Color(ThemeRegistry.parseHexColor(bgHex)) }.getOrDefault(activeTheme.background)
                        val previewSurf = runCatching { Color(ThemeRegistry.parseHexColor(surfHex)) }.getOrDefault(activeTheme.surface)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(cornerRadius.dp),
                            color = previewBg,
                            border = BorderStroke(1.5.dp, previewPrimary)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("LIVE PREVIEW — $editName", style = MaterialTheme.typography.labelLarge, color = previewPrimary)
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(cornerRadius.dp),
                                    color = previewSurf.copy(alpha = opacity)
                                ) {
                                    Text("developer@apex:~$ status [OK]", modifier = Modifier.padding(10.dp), color = activeTheme.textPrimary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Theme Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = bgHex, onValueChange = { bgHex = it }, label = { Text("Background HEX") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = surfHex, onValueChange = { surfHex = it }, label = { Text("Surface HEX") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = priHex, onValueChange = { priHex = it }, label = { Text("Primary HEX") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = secHex, onValueChange = { secHex = it }, label = { Text("Secondary HEX") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                    item {
                        OutlinedTextField(value = accHex, onValueChange = { accHex = it }, label = { Text("Accent HEX") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    item {
                        Text("Quick Primary Swatches", style = MaterialTheme.typography.labelSmall, color = activeTheme.textMuted)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("#FF00D9FF", "#FF00FF41", "#FFFCEE09", "#FFFF2E4C", "#FFBD93F9", "#FFE95420").forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(Color(ThemeRegistry.parseHexColor(hex)), CircleShape)
                                        .clickable { priHex = hex }
                                )
                            }
                        }
                    }
                    item {
                        Text("Corner Radius: ${cornerRadius}dp", style = MaterialTheme.typography.bodySmall, color = activeTheme.textPrimary)
                        Slider(value = cornerRadius.toFloat(), onValueChange = { cornerRadius = it.toInt() }, valueRange = 0f..24f)
                        Text("Panel Opacity: ${(opacity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = activeTheme.textPrimary)
                        Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.45f..1.0f)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            FontChoice.entries.forEach { fc ->
                                ApexBadgeChip(fc.displayName, activeTheme.primary, selected = fontChoice == fc, onClick = { fontChoice = fc })
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                val res = runCatching {
                                    ApexThemeConfig(
                                        id = "custom_${System.currentTimeMillis() % 100000}",
                                        name = editName.ifBlank { "Custom Theme" },
                                        isBuiltIn = false,
                                        backgroundHex = ThemeRegistry.parseHexColor(bgHex),
                                        surfaceHex = ThemeRegistry.parseHexColor(surfHex),
                                        elevatedSurfaceHex = ThemeRegistry.parseHexColor(surfHex),
                                        primaryHex = ThemeRegistry.parseHexColor(priHex),
                                        secondaryHex = ThemeRegistry.parseHexColor(secHex),
                                        accentHex = ThemeRegistry.parseHexColor(accHex),
                                        textPrimaryHex = activeTheme.textPrimaryHex,
                                        textMutedHex = activeTheme.textMutedHex,
                                        successHex = activeTheme.successHex,
                                        warningHex = activeTheme.warningHex,
                                        errorHex = activeTheme.errorHex,
                                        borderHex = activeTheme.borderHex,
                                        fontChoice = fontChoice,
                                        cornerRadiusDp = cornerRadius,
                                        panelOpacity = opacity
                                    )
                                }
                                res.onSuccess {
                                    viewModel.saveCustomTheme(it)
                                    statusMsg = "Saved & applied '${it.name}'"
                                }.onFailure {
                                    statusMsg = "Invalid color HEX: ${it.message}"
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = activeTheme.primary)
                        ) {
                            Text("Save & Apply Custom Theme", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                        if (statusMsg.isNotBlank()) {
                            Text(statusMsg, style = MaterialTheme.typography.bodySmall, color = activeTheme.accent)
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
            else -> {
                val exported = remember(activeTheme) { ThemeRegistry.toJson(activeTheme) }
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("EXPORT CURRENT THEME (NON-EXECUTABLE JSON)", style = MaterialTheme.typography.labelSmall, color = activeTheme.primary)
                            Spacer(Modifier.height(6.dp))
                            Text(exported, style = MaterialTheme.typography.bodySmall, color = activeTheme.textMuted)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(exported))
                                statusMsg = "Copied theme JSON to clipboard."
                            }) {
                                Text("Copy Theme JSON", color = activeTheme.primary)
                            }
                        }
                    }
                    item {
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("IMPORT VALIDATED THEME JSON", style = MaterialTheme.typography.labelSmall, color = activeTheme.accent)
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = importJson,
                                onValueChange = { importJson = it },
                                label = { Text("Paste apex-theme-v1 JSON") },
                                modifier = Modifier.fillMaxWidth().height(140.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val r = viewModel.importThemeJson(importJson)
                                    statusMsg = r.fold(
                                        onSuccess = { "Imported & applied '${it.name}'" },
                                        onFailure = { "Validation failed: ${it.message}" }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = activeTheme.accent)
                            ) {
                                Text("Validate & Import Theme", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                            if (statusMsg.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(statusMsg, style = MaterialTheme.typography.bodySmall, color = activeTheme.warning)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WallpaperStudioScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val theme = LocalApexTheme.current
    val context = LocalContext.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val snapshot by viewModel.systemSnapshot.collectAsStateWithLifecycle()
    val wp = prefs.wallpaper

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.updateWallpaper(wp.copy(preset = WallpaperPreset.CUSTOM_GALLERY, customUri = uri.toString()))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .navigationBarsPadding()
    ) {
        ApexScreenTopBar(
            title = "Wallpaper & Animation Studio",
            subtitle = "Zero-permission Photo Picker & 10 live Canvas engines",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Live Wallpaper + Animation Preview Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(theme.surface, RoundedCornerShape(14.dp))
                ) {
                    ApexWallpaperBackground(
                        wallpaper = wp,
                        theme = theme,
                        performanceMode = prefs.performanceMode,
                        isBatterySaver = snapshot.isBatterySaver,
                        reducedMotion = prefs.reducedMotion,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                        Text(wp.preset.displayName, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                        Text("Animation: ${wp.animationType.displayName}", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
                    ) {
                        Text("Pick Gallery Photo", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val uri = wp.customUri?.let { Uri.parse(it) }
                            viewModel.applyWallpaperToSystem(context, uri)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Set System Wallpaper", color = theme.primary)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                            putExtra(
                                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                                ComponentName(context, ApexLiveWallpaperService::class.java)
                            )
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Activate System-Wide Apex Live Wallpaper Service", color = theme.accent)
                }
            }

            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("WALLPAPER PRESETS", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WallpaperPreset.entries.filter { it != WallpaperPreset.CUSTOM_GALLERY }.forEach { preset ->
                            ApexBadgeChip(
                                text = preset.displayName,
                                color = theme.primary,
                                selected = wp.preset == preset,
                                onClick = { viewModel.updateWallpaper(wp.copy(preset = preset)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Dark Overlay Dimming: ${(wp.dimOverlay * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Slider(value = wp.dimOverlay, onValueChange = { viewModel.updateWallpaper(wp.copy(dimOverlay = it)) }, valueRange = 0f..0.85f)
                    Text("Vignette Intensity: ${(wp.vignette * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Slider(value = wp.vignette, onValueChange = { viewModel.updateWallpaper(wp.copy(vignette = it)) }, valueRange = 0f..0.8f)
                }
            }

            item {
                ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("ANIMATED WALLPAPER ENGINE (AUTO-PAUSES IN BACKGROUND & BATTERY SAVER)", style = MaterialTheme.typography.labelSmall, color = theme.accent)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnimationType.entries.forEach { anim ->
                            ApexBadgeChip(
                                text = anim.displayName,
                                color = theme.accent,
                                selected = wp.animationType == anim,
                                onClick = { viewModel.updateWallpaper(wp.copy(animationType = anim)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Animation Speed: ${String.format("%.1fx", wp.animationSpeed)}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Slider(value = wp.animationSpeed, onValueChange = { viewModel.updateWallpaper(wp.copy(animationSpeed = it)) }, valueRange = 0.2f..2.2f)
                    Text("Particle Density: ${(wp.animationDensity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Slider(value = wp.animationDensity, onValueChange = { viewModel.updateWallpaper(wp.copy(animationDensity = it)) }, valueRange = 0.2f..1.0f)
                    Text("Animation Opacity: ${(wp.animationOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Slider(value = wp.animationOpacity, onValueChange = { viewModel.updateWallpaper(wp.copy(animationOpacity = it)) }, valueRange = 0.1f..0.9f)
                }
            }
        }
    }
}
