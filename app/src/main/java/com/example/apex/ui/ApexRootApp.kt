package com.example.apex.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.apex.engine.theme.ApexLauncherTheme
import com.example.apex.ui.screens.ApiClientScreen
import com.example.apex.ui.screens.AppDrawerScreen
import com.example.apex.ui.screens.BootSplashScreen
import com.example.apex.ui.screens.DeveloperDashboardScreen
import com.example.apex.ui.screens.DeveloperToolboxScreen
import com.example.apex.ui.screens.FocusModeScreen
import com.example.apex.ui.screens.HomeContainerScreen
import com.example.apex.ui.screens.HomeEditorScreen
import com.example.apex.ui.screens.MacrosAndCommandsScreen
import com.example.apex.ui.screens.NetworkUtilsScreen
import com.example.apex.ui.screens.NotificationsCenterScreen
import com.example.apex.ui.screens.OnboardingWizardScreen
import com.example.apex.ui.screens.ProductivityHubScreen
import com.example.apex.ui.screens.SettingsHubScreen
import com.example.apex.ui.screens.SystemMonitorScreen
import com.example.apex.ui.screens.ThemeStudioScreen
import com.example.apex.ui.screens.UsageStatsScreen
import com.example.apex.ui.screens.WallpaperStudioScreen
import com.example.apex.ui.screens.WidgetsHubScreen
import com.example.apex.ui.screens.WorkspaceManagerScreen
import com.example.apex.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun ApexRootApp(
    viewModel: LauncherViewModel,
    homeTriggerFlow: SharedFlow<Unit>
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var splashDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { route ->
            if (route == "home") {
                navController.popBackStack("home", inclusive = false)
            } else {
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        homeTriggerFlow.collect {
            viewModel.setCommandPaletteVisible(false)
            viewModel.setStandbyVisible(false)
            navController.popBackStack("home", inclusive = false)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    ApexLauncherTheme(
        theme = activeTheme,
        fontChoice = prefs.fontChoice,
        fontScale = prefs.fontScale
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (prefs.bootAnimationEnabled && !splashDismissed) {
                BootSplashScreen(
                    appCount = apps.size,
                    onFinished = { splashDismissed = true }
                )
            } else if (!prefs.onboardingCompleted) {
                OnboardingWizardScreen(
                    viewModel = viewModel,
                    onComplete = { viewModel.setOnboardingCompleted(true) }
                )
            } else {
                NavHost(
                    navController = navController,
                    startDestination = "home"
                ) {
                    composable("home") {
                        HomeContainerScreen(
                            viewModel = viewModel,
                            onNavigate = { route ->
                                if (route == "home") navController.popBackStack("home", false)
                                else navController.navigate(route) { launchSingleTop = true }
                            }
                        )
                    }
                    composable("app_drawer") {
                        AppDrawerScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("theme_studio") {
                        ThemeStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("wallpaper_studio") {
                        WallpaperStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("workspace_manager") {
                        WorkspaceManagerScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("home_editor") {
                        HomeEditorScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("dev_dashboard") {
                        DeveloperDashboardScreen(
                            viewModel = viewModel,
                            onNavigate = { navController.navigate(it) { launchSingleTop = true } },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("dev_toolbox") {
                        DeveloperToolboxScreen(onBack = { navController.popBackStack() })
                    }
                    composable("api_client") {
                        ApiClientScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("network_utils") {
                        NetworkUtilsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("system_monitor") {
                        SystemMonitorScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("widgets_hub") {
                        WidgetsHubScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("notifications_center") {
                        NotificationsCenterScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("usage_stats") {
                        UsageStatsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("focus_mode") {
                        FocusModeScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("productivity_hub") {
                        ProductivityHubScreen(viewModel = viewModel, initialTab = "NOTES", onBack = { navController.popBackStack() })
                    }
                    composable("productivity_calendar") {
                        ProductivityHubScreen(viewModel = viewModel, initialTab = "CALENDAR", onBack = { navController.popBackStack() })
                    }
                    composable("productivity_timers") {
                        ProductivityHubScreen(viewModel = viewModel, initialTab = "TIMERS", onBack = { navController.popBackStack() })
                    }
                    composable("macros_editor") {
                        MacrosAndCommandsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable("settings_hub") {
                        SettingsHubScreen(
                            viewModel = viewModel,
                            initialSection = "GENERAL",
                            onNavigate = { navController.navigate(it) { launchSingleTop = true } },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("settings_permissions") {
                        SettingsHubScreen(
                            viewModel = viewModel,
                            initialSection = "PERMS",
                            onNavigate = { navController.navigate(it) { launchSingleTop = true } },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 72.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}
