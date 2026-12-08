package com.example.apex.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apex.core.model.LauncherMode
import com.example.apex.core.model.WallpaperPreset
import com.example.apex.engine.theme.LocalApexTheme
import com.example.apex.engine.theme.ThemeRegistry
import com.example.apex.ui.components.ApexPanelCard
import com.example.apex.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.delay

@Composable
fun BootSplashScreen(
    appCount: Int,
    onFinished: () -> Unit
) {
    val theme = LocalApexTheme.current
    val stages = remember(appCount) {
        listOf(
            "[ OK ] Initializing Apex Launcher core",
            "[ OK ] Loading theme & interface engine",
            "[ OK ] Discovering installed applications ($appCount found)",
            "[ OK ] Preparing offline SQLite workspace",
            "[ OK ] Loading user preferences"
        )
    }
    var visibleCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        for (i in 1..stages.size) {
            delay(170L)
            visibleCount = i
        }
        delay(420L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable { onFinished() }
            .padding(24.dp)
    ) {
        Column(modifier = Modifier.align(Alignment.CenterStart)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Terminal, contentDescription = "Apex logo", tint = theme.primary, modifier = Modifier.size(32.dp))
                Text("APEX LAUNCHER", style = MaterialTheme.typography.headlineMedium, color = theme.primary)
            }
            Text("Developer & Hacker Edition • Launcher Startup Sequence", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
            Spacer(Modifier.height(24.dp))
            stages.take(visibleCount).forEach { line ->
                Text(text = line, style = MaterialTheme.typography.bodyMedium, color = theme.success)
                Spacer(Modifier.height(6.dp))
            }
            if (visibleCount >= stages.size) {
                Spacer(Modifier.height(14.dp))
                Text("System ready.\nWelcome, Developer.", style = MaterialTheme.typography.titleLarge, color = theme.textPrimary)
            }
        }
        Text(
            text = "Tap anywhere to enter immediately",
            style = MaterialTheme.typography.labelSmall,
            color = theme.textMuted,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun OnboardingWizardScreen(
    viewModel: LauncherViewModel,
    onComplete: () -> Unit
) {
    val theme = LocalApexTheme.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val isDefault by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 5

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refreshSystemAndApps()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("APEX SETUP  [${step + 1}/$totalSteps]", style = MaterialTheme.typography.labelLarge, color = theme.primary)
            TextButton(
                onClick = {
                    viewModel.setOnboardingCompleted(true)
                    onComplete()
                },
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text("Skip", color = theme.textMuted)
            }
        }

        Spacer(Modifier.height(12.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (step) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Welcome, Developer.", style = MaterialTheme.typography.displayMedium, color = theme.textPrimary)
                        Text(
                            "Apex Launcher transforms your Android home screen into a fast, offline-first Linux terminal, IDE workstation, or Cyberpunk HUD—with real app launching, widgets, and developer tools.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = theme.textMuted
                        )
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Core Capabilities", style = MaterialTheme.typography.titleMedium, color = theme.primary)
                            Spacer(Modifier.height(8.dp))
                            listOf(
                                "• 8 distinct home screen modes (Terminal, VS Code, Cyberpunk, Matrix, Minimal, Workstation, Grid, SOC)",
                                "• Allowlisted Terminal Engine & VS Code Command Palette",
                                "• 21 built-in developer themes + live HEX Theme Designer",
                                "• Offline Developer Toolbox, OkHttp API Client & Real Hardware Monitor"
                            ).forEach {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Default Home Launcher", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
                        Text(
                            "Set Apex as your Android Home screen using the official Android Home Role selector. You can revert to your original launcher anytime in Android Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textMuted
                        )
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(
                                    if (isDefault) Icons.Default.CheckCircle else Icons.Default.Home,
                                    contentDescription = "Default launcher status",
                                    tint = if (isDefault) theme.success else theme.warning
                                )
                                Text(
                                    if (isDefault) "Apex Launcher is currently your default Home app." else "Apex Launcher is not yet set as default.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textPrimary
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    roleLauncher.launch(viewModel.container.defaultLauncher.createRequestDefaultLauncherIntent())
                                },
                                modifier = Modifier.fillMaxWidth().testTag("set_default_launcher_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
                            ) {
                                Text("Select Default Home App", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                2 -> {
                    Column {
                        Text("Choose Interface Mode", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
                        Text("Switch freely between all 8 modes at any time.", style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LauncherMode.entries) { mode ->
                                val selected = prefs.activeMode == mode
                                ApexPanelCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    borderColor = if (selected) theme.primary else theme.border,
                                    onClick = { viewModel.setMode(mode) }
                                ) {
                                    Text(mode.displayName, style = MaterialTheme.typography.titleMedium, color = if (selected) theme.primary else theme.textPrimary)
                                    Text(mode.description, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                                }
                            }
                        }
                    }
                }
                3 -> {
                    Column {
                        Text("Select Theme & Wallpaper", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ThemeRegistry.builtInThemes.take(10)) { t ->
                                val selected = prefs.activeThemeId == t.id
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable { viewModel.setTheme(t.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = t.surface,
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) t.primary else t.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(t.name, color = t.textPrimary, style = MaterialTheme.typography.titleMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(Modifier.size(16.dp).background(t.primary, CircleShape))
                                            Box(Modifier.size(16.dp).background(t.secondary, CircleShape))
                                            Box(Modifier.size(16.dp).background(t.accent, CircleShape))
                                        }
                                    }
                                }
                            }
                            item {
                                Spacer(Modifier.height(8.dp))
                                Text("Wallpaper Preset", style = MaterialTheme.typography.labelLarge, color = theme.primary)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(WallpaperPreset.CYBERPUNK_CITY, WallpaperPreset.CIRCUIT_MACRO, WallpaperPreset.AMOLED_PURE).forEach { wp ->
                                        OutlinedButton(
                                            onClick = { viewModel.updateWallpaper(prefs.wallpaper.copy(preset = wp)) },
                                            border = BorderStroke(1.dp, if (prefs.wallpaper.preset == wp) theme.primary else theme.border)
                                        ) {
                                            Text(wp.displayName.substringBefore(" "), color = theme.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Optional Access & Ready", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
                        Text(
                            "Apex Launcher works 100% offline with zero mandatory runtime permissions. Optionally grant Notification or Usage access later from Permission Manager.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textMuted
                        )
                        ApexPanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Gesture Defaults", style = MaterialTheme.typography.titleMedium, color = theme.primary)
                            Spacer(Modifier.height(6.dp))
                            Text("• Swipe Up → Open App Drawer", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            Text("• Swipe Down → Open VS Code Command Palette", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            Text("• Swipe Left/Right → Switch Workspace", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                            Text("• Double Tap → Decorative Standby Clock", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (step > 0) {
                OutlinedButton(onClick = { step-- }) {
                    Text("Back", color = theme.textPrimary)
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }
            Button(
                onClick = {
                    if (step < totalSteps - 1) step++
                    else {
                        viewModel.setOnboardingCompleted(true)
                        onComplete()
                    }
                },
                modifier = Modifier.testTag("onboarding_next_button"),
                colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
            ) {
                Text(
                    if (step < totalSteps - 1) "Next" else "Launch Workspace",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
