package com.example.apex.core.launcher

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.UserManager
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.apex.core.database.AppOverrideDao
import com.example.apex.core.database.AppOverrideEntity
import com.example.apex.core.model.AppCategory
import com.example.apex.core.model.AppInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppDiscoveryRepository(
    private val context: Context,
    private val appOverrideDao: AppOverrideDao
) {
    private val pm: PackageManager = context.packageManager
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val iconCache = LruCache<String, ImageBitmap>(180)
    private var receiverRegistered = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == Intent.ACTION_PACKAGE_ADDED ||
                action == Intent.ACTION_PACKAGE_REMOVED ||
                action == Intent.ACTION_PACKAGE_CHANGED ||
                action == Intent.ACTION_PACKAGE_REPLACED
            ) {
                intent.data?.schemeSpecificPart?.let { iconCache.remove(it) }
                CoroutineScope(Dispatchers.IO).launch { refreshApps() }
            }
        }
    }

    fun registerPackageReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(packageReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(packageReceiver, filter)
            }
            receiverRegistered = true
        } catch (_: Exception) {
        }
    }

    fun unregisterPackageReceiver() {
        if (!receiverRegistered) return
        try {
            context.unregisterReceiver(packageReceiver)
            receiverRegistered = false
        } catch (_: Exception) {
        }
    }

    suspend fun refreshApps() = withContext(Dispatchers.IO) {
        val overrides = appOverrideDao.getAllOnce().associateBy { it.packageName }
        val discovered = mutableListOf<AppInfo>()
        val seenKeys = mutableSetOf<String>()

        try {
            val profiles = userManager?.userProfiles ?: listOf(android.os.Process.myUserHandle())
            if (launcherApps != null) {
                for (profile in profiles) {
                    val serial = userManager?.getSerialNumberForUser(profile) ?: 0L
                    val activities = try {
                        launcherApps.getActivityList(null, profile)
                    } catch (_: Exception) {
                        emptyList()
                    }
                    for (info in activities) {
                        val pkg = info.componentName.packageName
                        if (pkg == context.packageName) continue
                        val key = "$pkg/$serial"
                        if (!seenKeys.add(key)) continue
                        val label = info.label?.toString().orEmpty().ifBlank { pkg }
                        val pkgInfo = runCatching { pm.getPackageInfo(pkg, 0) }.getOrNull()
                        val appFlags = info.applicationInfo.flags
                        val isSystem = (appFlags and ApplicationInfo.FLAG_SYSTEM) != 0
                        val override = overrides[pkg]
                        val autoCategory = classifyApp(pkg, label, info.applicationInfo)
                        val resolvedCategory = override?.customCategory?.let { AppCategory.fromName(it) } ?: autoCategory
                        discovered.add(
                            AppInfo(
                                packageName = pkg,
                                activityName = info.componentName.className,
                                label = label,
                                customLabel = override?.customLabel,
                                category = resolvedCategory,
                                isManualCategory = override?.customCategory != null,
                                isFavorite = override?.isFavorite ?: false,
                                isHidden = override?.isHidden ?: false,
                                isPrivate = override?.isPrivate ?: false,
                                isSystemApp = isSystem,
                                versionName = pkgInfo?.versionName.orEmpty(),
                                firstInstallTime = pkgInfo?.firstInstallTime ?: 0L,
                                lastUpdateTime = pkgInfo?.lastUpdateTime ?: 0L,
                                launchCount = override?.launchCount ?: 0,
                                lastLaunchedAt = override?.lastLaunchedAt ?: 0L,
                                userSerialNumber = serial
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }

        if (discovered.isEmpty()) {
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(mainIntent, 0)
            for (ri in resolved) {
                val pkg = ri.activityInfo.packageName
                if (pkg == context.packageName) continue
                if (!seenKeys.add(pkg)) continue
                val label = ri.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                val pkgInfo = runCatching { pm.getPackageInfo(pkg, 0) }.getOrNull()
                val appInfo = ri.activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val override = overrides[pkg]
                val autoCategory = classifyApp(pkg, label, appInfo)
                val resolvedCategory = override?.customCategory?.let { AppCategory.fromName(it) } ?: autoCategory
                discovered.add(
                    AppInfo(
                        packageName = pkg,
                        activityName = ri.activityInfo.name,
                        label = label,
                        customLabel = override?.customLabel,
                        category = resolvedCategory,
                        isManualCategory = override?.customCategory != null,
                        isFavorite = override?.isFavorite ?: false,
                        isHidden = override?.isHidden ?: false,
                        isPrivate = override?.isPrivate ?: false,
                        isSystemApp = isSystem,
                        versionName = pkgInfo?.versionName.orEmpty(),
                        firstInstallTime = pkgInfo?.firstInstallTime ?: 0L,
                        lastUpdateTime = pkgInfo?.lastUpdateTime ?: 0L,
                        launchCount = override?.launchCount ?: 0,
                        lastLaunchedAt = override?.lastLaunchedAt ?: 0L
                    )
                )
            }
        }

        _apps.value = discovered.sortedBy { it.displayLabel.lowercase() }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val drawable = pm.getApplicationIcon(packageName)
                val bmp = drawableToBitmap(drawable, 128)
                val img = bmp.asImageBitmap()
                iconCache.put(packageName, img)
                img
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    suspend fun launchApp(app: AppInfo): Boolean {
        val launched = withContext(Dispatchers.Main) {
            try {
                if (launcherApps != null && app.activityName.isNotBlank()) {
                    val user = userManager?.getUserForSerialNumber(app.userSerialNumber)
                        ?: android.os.Process.myUserHandle()
                    launcherApps.startMainActivity(
                        ComponentName(app.packageName, app.activityName),
                        user,
                        null,
                        null
                    )
                    true
                } else {
                    val intent = pm.getLaunchIntentForPackage(app.packageName)
                        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (intent != null) {
                        context.startActivity(intent)
                        true
                    } else {
                        false
                    }
                }
            } catch (_: Exception) {
                val fallback = pm.getLaunchIntentForPackage(app.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (fallback != null) {
                    runCatching { context.startActivity(fallback) }.isSuccess
                } else {
                    false
                }
            }
        }
        if (launched) {
            withContext(Dispatchers.IO) {
                val existing = appOverrideDao.getByPackage(app.packageName) ?: AppOverrideEntity(app.packageName)
                appOverrideDao.upsert(
                    existing.copy(
                        launchCount = existing.launchCount + 1,
                        lastLaunchedAt = System.currentTimeMillis()
                    )
                )
                refreshApps()
            }
        }
        return launched
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestUninstall(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun openSystemSettings(action: String): Boolean {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun openUrl(url: String): Boolean {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    suspend fun toggleFavorite(packageName: String, favorite: Boolean? = null) {
        val existing = appOverrideDao.getByPackage(packageName) ?: AppOverrideEntity(packageName)
        val next = favorite ?: !existing.isFavorite
        appOverrideDao.upsert(existing.copy(isFavorite = next))
        refreshApps()
    }

    suspend fun setHidden(packageName: String, hidden: Boolean) {
        val existing = appOverrideDao.getByPackage(packageName) ?: AppOverrideEntity(packageName)
        appOverrideDao.upsert(existing.copy(isHidden = hidden))
        refreshApps()
    }

    suspend fun setPrivate(packageName: String, isPrivate: Boolean) {
        val existing = appOverrideDao.getByPackage(packageName) ?: AppOverrideEntity(packageName)
        appOverrideDao.upsert(existing.copy(isPrivate = isPrivate, isHidden = isPrivate || existing.isHidden))
        refreshApps()
    }

    suspend fun setCustomLabel(packageName: String, customLabel: String?) {
        val existing = appOverrideDao.getByPackage(packageName) ?: AppOverrideEntity(packageName)
        appOverrideDao.upsert(existing.copy(customLabel = customLabel?.takeIf { it.isNotBlank() }))
        refreshApps()
    }

    suspend fun setManualCategory(packageName: String, category: AppCategory?) {
        val existing = appOverrideDao.getByPackage(packageName) ?: AppOverrideEntity(packageName)
        appOverrideDao.upsert(existing.copy(customCategory = category?.name))
        refreshApps()
    }

    companion object {
        fun classifyApp(packageName: String, label: String, appInfo: ApplicationInfo?): AppCategory {
            val haystack = "${packageName.lowercase()} ${label.lowercase()}"
            return when {
                haystack.containsAny("github", "gitlab", "termux", "acode", "vscode", "code", "git", "studio", "docker", "postman", "insomnia") -> AppCategory.DEVELOPMENT
                haystack.containsAny("python", "kotlin", "java", "compiler", "ide", "vim", "emacs", "lua", "rust") -> AppCategory.PROGRAMMING
                haystack.containsAny("vpn", "wireguard", "openvpn", "bitwarden", "keepass", "auth", "authenticator", "proton", "tor", "firewall", "security") -> AppCategory.CYBERSECURITY
                haystack.containsAny("ssh", "juice", "termius", "ping", "net", "wifi", "dns", "ftp", "smb", "tailscale") -> AppCategory.NETWORKING
                haystack.containsAny("sql", "sqlite", "mongo", "redis", "postgres", "db", "database") -> AppCategory.DATABASES
                haystack.containsAny("aws", "azure", "gcp", "cloud", "drive", "dropbox", "onedrive", "nextcloud") -> AppCategory.CLOUD_SERVICES
                haystack.containsAny("whatsapp", "telegram", "signal", "slack", "discord", "gmail", "mail", "outlook", "messages", "phone", "dialer", "contacts", "sms", "messenger") -> AppCategory.COMMUNICATION
                haystack.containsAny("instagram", "reddit", "twitter", "facebook", "linkedin", "tiktok", "snapchat", "threads", "mastodon", "bluesky") -> AppCategory.SOCIAL_MEDIA
                haystack.containsAny("calendar", "notes", "notion", "obsidian", "todo", "tasks", "docs", "sheets", "office", "keep", "trello", "jira") -> AppCategory.PRODUCTIVITY
                haystack.containsAny("bank", "chase", "wells", "hdfc", "icici", "sbi", "monzo", "revolut") -> AppCategory.BANKING
                haystack.containsAny("pay", "wallet", "finance", "crypto", "coinbase", "robinhood", "venmo", "paypal", "stripe", "upi") -> AppCategory.FINANCE
                haystack.containsAny("amazon", "ebay", "shop", "store", "flipkart", "walmart", "target", "aliexpress") -> AppCategory.SHOPPING
                haystack.containsAny("camera", "photo", "gallery", "lightroom", "snapseed", "vsco", "pixelmator") -> AppCategory.PHOTOGRAPHY
                haystack.containsAny("youtube", "spotify", "netflix", "music", "video", "twitch", "vlc", "plex", "podcast", "audible") -> AppCategory.ENTERTAINMENT
                haystack.containsAny("game", "chess", "minecraft", "pubg", "steam", "playgames", "roblox") -> AppCategory.GAMES
                haystack.containsAny("maps", "uber", "lyft", "flight", "airbnb", "booking", "transit", "waze") -> AppCategory.TRAVEL
                haystack.containsAny("duolingo", "khan", "coursera", "udemy", "anki", "kindle", "wikipedia", "scholar") -> AppCategory.EDUCATION
                haystack.containsAny("zoom", "teams", "meet", "salesforce", "hubspot", "invoice") -> AppCategory.BUSINESS
                haystack.containsAny("settings", "systemui", "files", "documentsui", "packageinstaller", "devicehealth") -> AppCategory.SYSTEM_TOOLS
                haystack.containsAny("calculator", "clock", "deskclock", "weather", "compass", "recorder", "flashlight", "chrome", "browser", "firefox", "brave") -> AppCategory.UTILITIES
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null -> when (appInfo.category) {
                    ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
                    ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> AppCategory.ENTERTAINMENT
                    ApplicationInfo.CATEGORY_IMAGE -> AppCategory.PHOTOGRAPHY
                    ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL_MEDIA
                    ApplicationInfo.CATEGORY_MAPS -> AppCategory.TRAVEL
                    ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
                    else -> AppCategory.UNCATEGORIZED
                }
                else -> AppCategory.UNCATEGORIZED
            }
        }

        private fun String.containsAny(vararg keywords: String): Boolean = keywords.any { this.contains(it) }
    }
}

class DefaultLauncherManager(private val context: Context) {

    fun isDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val res = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return res?.activityInfo?.packageName == context.packageName
    }

    fun createRequestDefaultLauncherIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openHomeSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
