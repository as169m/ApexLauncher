package com.example.apex.services

import android.app.Notification
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.example.apex.core.model.LauncherNotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

object NotificationBridge {
    private val _notifications = MutableStateFlow<List<LauncherNotificationItem>>(emptyList())
    val notifications: StateFlow<List<LauncherNotificationItem>> = _notifications.asStateFlow()

    @Volatile
    var hideSensitivePreviews: Boolean = true

    @Volatile
    internal var dismissCallback: ((String) -> Unit)? = null

    fun update(items: List<LauncherNotificationItem>) {
        _notifications.value = items
    }

    fun dismiss(key: String) {
        dismissCallback?.invoke(key)
    }
}

class ApexNotificationListenerService : NotificationListenerService() {

    private val otpPattern = Regex("""\b\d{4,8}\b""")
    private val sensitiveKeywords = listOf("otp", "verification", "code", "bank", "transaction", "pin", "password", "credit", "debit", "balance")

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationBridge.dismissCallback = { key ->
            runCatching { cancelNotification(key) }
        }
        publishActive()
    }

    override fun onListenerDisconnected() {
        NotificationBridge.dismissCallback = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publishActive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publishActive()
    }

    private fun publishActive() {
        val list = runCatching { activeNotifications }.getOrNull().orEmpty()
        val pm = applicationContext.packageManager
        val mapped = list.mapNotNull { sbn ->
            if (sbn.packageName == packageName) return@mapNotNull null
            val extras = sbn.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val appName = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
            }.getOrDefault(sbn.packageName.substringAfterLast('.'))

            val lowerCombined = "${title.lowercase()} ${rawText.lowercase()} ${sbn.packageName.lowercase()}"
            val looksSensitive = sensitiveKeywords.any { lowerCombined.contains(it) } || otpPattern.containsMatchIn(rawText)
            val shouldRedact = NotificationBridge.hideSensitivePreviews || looksSensitive

            val category = when (sbn.notification.category) {
                Notification.CATEGORY_MESSAGE, Notification.CATEGORY_EMAIL, Notification.CATEGORY_CALL -> "Communication"
                Notification.CATEGORY_ALARM, Notification.CATEGORY_EVENT, Notification.CATEGORY_REMINDER -> "Business"
                Notification.CATEGORY_SYSTEM, Notification.CATEGORY_SERVICE, Notification.CATEGORY_STATUS -> "System"
                else -> "General"
            }

            LauncherNotificationItem(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = title.ifBlank { appName },
                preview = if (shouldRedact) "Content redacted for privacy" else rawText.take(120),
                isRedacted = shouldRedact,
                category = category,
                postTime = sbn.postTime,
                isClearable = sbn.isClearable
            )
        }.sortedByDescending { it.postTime }

        NotificationBridge.update(mapped)
    }
}

class ApexLiveWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = ApexMatrixEngine()

    inner class ApexMatrixEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00FF41")
            textSize = 28f
            typeface = android.graphics.Typeface.MONOSPACE
        }
        private val fadePaint = Paint().apply {
            color = Color.argb(42, 4, 8, 12)
        }
        private val glyphs = "01ABCDEFGHIJKLMNOPQRSTUVWXYZ<>{}[]/\\$#@"
        private var columns: IntArray = IntArray(0)

        private val drawRunnable = object : Runnable {
            override fun run() {
                if (!visible) return
                drawFrame()
                handler.postDelayed(this, 66L)
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                handler.post(drawRunnable)
            } else {
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            visible = false
            handler.removeCallbacks(drawRunnable)
            super.onSurfaceDestroyed(holder)
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val colCount = (canvas.width / 32).coerceAtLeast(1)
                    if (columns.size != colCount) {
                        columns = IntArray(colCount) { Random.nextInt(0, 40) }
                        canvas.drawColor(Color.parseColor("#080C14"))
                    } else {
                        canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), fadePaint)
                    }
                    for (i in columns.indices) {
                        val ch = glyphs[Random.nextInt(glyphs.length)].toString()
                        val x = i * 32f
                        val y = columns[i] * 32f
                        textPaint.alpha = if (Random.nextFloat() > 0.85f) 240 else 150
                        canvas.drawText(ch, x, y, textPaint)
                        if (y > canvas.height && Random.nextFloat() > 0.94f) {
                            columns[i] = 0
                        } else {
                            columns[i]++
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }
}
