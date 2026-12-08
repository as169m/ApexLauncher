package com.example.apex.core.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent

class ApexWidgetHostManager(private val context: Context) {
    companion object {
        const val HOST_ID = 0xA9E1
    }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context, HOST_ID)

    private var listening = false

    fun startListening() {
        if (!listening) {
            runCatching {
                appWidgetHost.startListening()
                listening = true
            }
        }
    }

    fun stopListening() {
        if (listening) {
            runCatching {
                appWidgetHost.stopListening()
                listening = false
            }
        }
    }

    fun getInstalledProviders(): List<AppWidgetProviderInfo> {
        return runCatching {
            appWidgetManager.installedProviders.sortedBy {
                it.loadLabel(context.packageManager).lowercase()
            }
        }.getOrDefault(emptyList())
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun bindIfAllowed(appWidgetId: Int, provider: AppWidgetProviderInfo): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider.provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, provider: AppWidgetProviderInfo): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
        }
    }

    fun createHostView(appWidgetId: Int): AppWidgetHostView? {
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(context, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull()
    }
}
