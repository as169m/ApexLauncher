package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.apex.ApexApplication
import com.example.apex.ui.ApexRootApp
import com.example.apex.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory((application as ApexApplication).container)
    }

    private val homeTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as ApexApplication).container
        container.widgetHost.startListening()

        lifecycleScope.launch {
            viewModel.prefs.collect { prefs ->
                if (prefs.screenshotProtection) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        setContent {
            ApexRootApp(
                viewModel = viewModel,
                homeTriggerFlow = homeTrigger
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeTrigger.tryEmit(Unit)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemAndApps()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            (application as ApexApplication).container.widgetHost.stopListening()
        }
    }
}
