package com.example.apex.core.systeminfo

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import com.example.apex.core.model.ApiHttpMethod
import com.example.apex.core.model.ApiResponseData
import com.example.apex.core.model.AppCategory
import com.example.apex.core.model.NetworkDiagnosticResult
import com.example.apex.core.model.SystemSnapshot
import com.example.apex.core.model.UsageStatItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URL
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection

class SystemMonitorRepository(private val context: Context) {

    fun collectSnapshot(): SystemSnapshot {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val powerSource = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "Battery"
        }
        val tempC = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val healthInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val batteryHealth = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isBatterySaver = powerManager?.isPowerSaveMode ?: false
        val thermalStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && powerManager != null) {
            when (powerManager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "Nominal"
            }
        } else {
            "Unsupported (API < 29)"
        }

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val runtime = Runtime.getRuntime()
        val appMemMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)

        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalStorage = statFs?.totalBytes ?: 0L
        val availStorage = statFs?.availableBytes ?: 0L

        val dm = context.resources.displayMetrics
        val resolution = "${dm.widthPixels} x ${dm.heightPixels}"
        val refreshHz = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display?.refreshRate ?: 60f
            } else {
                60f
            }
        }.getOrDefault(60f)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNet = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(activeNet)
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val netType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Connected"
        }

        val localIp = findLocalIpv4()
        val uptimeMs = SystemClock.elapsedRealtime()
        val hours = TimeUnit.MILLISECONDS.toHours(uptimeMs)
        val mins = TimeUnit.MILLISECONDS.toMinutes(uptimeMs) % 60
        val uptimeStr = String.format("%02dh %02dm", hours, mins)

        val uid = Process.myUid()
        val rx = TrafficStats.getUidRxBytes(uid)
        val tx = TrafficStats.getUidTxBytes(uid)

        return SystemSnapshot(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "N/A",
            cpuAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            uptimeFormatted = uptimeStr,
            screenResolution = resolution,
            screenDensityDpi = dm.densityDpi,
            refreshRateHz = refreshHz,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            powerSource = powerSource,
            batteryTempC = tempC,
            batteryVoltageMv = voltageMv,
            batteryHealth = batteryHealth,
            isBatterySaver = isBatterySaver,
            totalRamBytes = memInfo.totalMem,
            availRamBytes = memInfo.availMem,
            isLowMemory = memInfo.lowMemory,
            appMemoryMb = appMemMb,
            totalStorageBytes = totalStorage,
            availStorageBytes = availStorage,
            thermalStatus = thermalStatus,
            networkType = netType,
            hasInternet = hasInternet,
            isVpnActive = isVpn,
            localIp = localIp,
            rxBytes = rx,
            txBytes = tx
        )
    }

    fun findLocalIpv4(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                for (addr in ni.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: continue
                    }
                }
            }
            "Unavailable"
        } catch (_: Exception) {
            "Unavailable"
        }
    }

    fun listNetworkInterfaces(): List<String> {
        return try {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .filter { it.isUp }
                .map { ni ->
                    val addrs = ni.inetAddresses.toList()
                        .mapNotNull { it.hostAddress?.substringBefore("%") }
                        .joinToString(", ")
                    "${ni.name}: ${addrs.ifBlank { "No IP" }}"
                }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun isNotificationListenerEnabled(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        return enabled.contains(context.packageName)
    }

    fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    suspend fun queryUsageStats(
        days: Int,
        labelLookup: Map<String, Pair<String, AppCategory>>
    ): List<UsageStatItem> = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) return@withContext emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext emptyList()
        val end = System.currentTimeMillis()
        val start = end - TimeUnit.DAYS.toMillis(days.toLong())
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end).orEmpty()
        stats.groupBy { it.packageName }
            .mapNotNull { (pkg, list) ->
                val total = list.sumOf { it.totalTimeInForeground }
                if (total <= 0L) return@mapNotNull null
                val lastUsed = list.maxOf { it.lastTimeUsed }
                val meta = labelLookup[pkg]
                UsageStatItem(
                    packageName = pkg,
                    appLabel = meta?.first ?: pkg.substringAfterLast('.'),
                    category = meta?.second ?: AppCategory.UNCATEGORIZED,
                    totalTimeMs = total,
                    lastTimeUsed = lastUsed
                )
            }
            .sortedByDescending { it.totalTimeMs }
            .take(25)
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes < 0L) return "Unsupported"
            val gb = bytes / (1024.0 * 1024.0 * 1024.0)
            if (gb >= 1.0) return String.format("%.1f GB", gb)
            val mb = bytes / (1024.0 * 1024.0)
            if (mb >= 1.0) return String.format("%.1f MB", mb)
            val kb = bytes / 1024.0
            return String.format("%.1f KB", kb)
        }
    }
}

class NetworkDiagnosticsEngine {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun dnsLookup(host: String): NetworkDiagnosticResult = withContext(Dispatchers.IO) {
        val cleanHost = host.trim().removePrefix("https://").removePrefix("http://").substringBefore("/")
        val start = SystemClock.elapsedRealtime()
        try {
            val addresses = InetAddress.getAllByName(cleanHost)
            val elapsed = SystemClock.elapsedRealtime() - start
            val lines = addresses.joinToString("\n") { "${it.hostAddress} (${it.canonicalHostName})" }
            NetworkDiagnosticResult("DNS Lookup: $cleanHost", lines, elapsed, true)
        } catch (e: Exception) {
            NetworkDiagnosticResult("DNS Lookup Failed: $cleanHost", e.message ?: "Resolution error", null, false)
        }
    }

    suspend fun httpConnectivityTest(urlInput: String): NetworkDiagnosticResult = withContext(Dispatchers.IO) {
        val normalized = if (urlInput.startsWith("http://") || urlInput.startsWith("https://")) urlInput.trim() else "https://${urlInput.trim()}"
        val start = SystemClock.elapsedRealtime()
        try {
            val req = Request.Builder().url(normalized).head().build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = SystemClock.elapsedRealtime() - start
                val tls = resp.handshake?.tlsVersion?.javaName ?: "Plain HTTP"
                val details = "HTTP ${resp.code} ${resp.message}\nProtocol: ${resp.protocol}\nTLS: $tls\nServer: ${resp.header("Server") ?: "N/A"}"
                NetworkDiagnosticResult("HTTP Check: $normalized", details, elapsed, resp.isSuccessful || resp.code in 300..399)
            }
        } catch (e: Exception) {
            NetworkDiagnosticResult("HTTP Check Failed: $normalized", e.message ?: "Connection failed", null, false)
        }
    }

    suspend fun inspectTlsCertificate(hostInput: String): NetworkDiagnosticResult = withContext(Dispatchers.IO) {
        val normalized = if (hostInput.startsWith("https://")) hostInput.trim() else "https://${hostInput.trim().removePrefix("http://")}"
        val start = SystemClock.elapsedRealtime()
        try {
            val conn = URL(normalized).openConnection() as HttpsURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.connect()
            val elapsed = SystemClock.elapsedRealtime() - start
            val cert = conn.serverCertificates.firstOrNull() as? X509Certificate
            val cipher = conn.cipherSuite
            conn.disconnect()
            if (cert != null) {
                val info = buildString {
                    appendLine("Subject: ${cert.subjectX500Principal.name}")
                    appendLine("Issuer: ${cert.issuerX500Principal.name}")
                    appendLine("Valid Until: ${cert.notAfter}")
                    appendLine("Cipher: $cipher")
                }.trim()
                NetworkDiagnosticResult("TLS Certificate: $normalized", info, elapsed, true)
            } else {
                NetworkDiagnosticResult("TLS Certificate: $normalized", "No X.509 certificate presented", elapsed, false)
            }
        } catch (e: Exception) {
            NetworkDiagnosticResult("TLS Inspection Failed", e.message ?: "Handshake error", null, false)
        }
    }

    suspend fun lookupPublicIp(): NetworkDiagnosticResult = withContext(Dispatchers.IO) {
        val start = SystemClock.elapsedRealtime()
        try {
            val req = Request.Builder().url("https://api.ipify.org?format=text").get().build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = SystemClock.elapsedRealtime() - start
                val ip = resp.body?.string()?.trim().orEmpty()
                NetworkDiagnosticResult(
                    "Public IP (api.ipify.org)",
                    if (resp.isSuccessful && ip.isNotBlank()) "External IP: $ip" else "HTTP ${resp.code}",
                    elapsed,
                    resp.isSuccessful
                )
            }
        } catch (e: Exception) {
            NetworkDiagnosticResult("Public IP Lookup Failed", e.message ?: "Offline or unreachable", null, false)
        }
    }

    suspend fun executeApiRequest(
        method: ApiHttpMethod,
        url: String,
        headersMap: Map<String, String>,
        bodyText: String,
        contentType: String = "application/json"
    ): ApiResponseData = withContext(Dispatchers.IO) {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url.trim() else "https://${url.trim()}"
        val start = SystemClock.elapsedRealtime()
        try {
            val builder = Request.Builder().url(normalized)
            val headersBuilder = Headers.Builder()
            headersMap.forEach { (k, v) ->
                if (k.isNotBlank()) headersBuilder.add(k.trim(), v.trim())
            }
            builder.headers(headersBuilder.build())

            val mediaType = "$contentType; charset=utf-8".toMediaTypeOrNull()
            when (method) {
                ApiHttpMethod.GET -> builder.get()
                ApiHttpMethod.HEAD -> builder.head()
                ApiHttpMethod.DELETE -> if (bodyText.isBlank()) builder.delete() else builder.delete(bodyText.toRequestBody(mediaType))
                ApiHttpMethod.POST -> builder.post(bodyText.toRequestBody(mediaType))
                ApiHttpMethod.PUT -> builder.put(bodyText.toRequestBody(mediaType))
                ApiHttpMethod.PATCH -> builder.patch(bodyText.toRequestBody(mediaType))
                ApiHttpMethod.OPTIONS -> builder.method("OPTIONS", null)
            }

            httpClient.newCall(builder.build()).execute().use { resp ->
                val elapsed = SystemClock.elapsedRealtime() - start
                val respHeaders = mutableMapOf<String, String>()
                for (i in 0 until resp.headers.size) {
                    respHeaders[resp.headers.name(i)] = resp.headers.value(i)
                }
                val body = resp.body?.string().orEmpty()
                ApiResponseData(
                    statusCode = resp.code,
                    statusMessage = resp.message,
                    latencyMs = elapsed,
                    headers = respHeaders,
                    body = body,
                    tlsVersion = resp.handshake?.tlsVersion?.javaName
                )
            }
        } catch (e: Exception) {
            val elapsed = SystemClock.elapsedRealtime() - start
            ApiResponseData(
                statusCode = 0,
                statusMessage = "Error",
                latencyMs = elapsed,
                headers = emptyMap(),
                body = "",
                error = e.message ?: "Request failed"
            )
        }
    }
}
