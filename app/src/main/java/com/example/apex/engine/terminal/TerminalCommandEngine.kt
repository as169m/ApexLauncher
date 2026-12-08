package com.example.apex.engine.terminal

import android.provider.Settings
import android.util.Base64
import com.example.apex.core.database.AliasEntity
import com.example.apex.core.database.MacroEntity
import com.example.apex.core.model.AppInfo
import com.example.apex.core.model.FontChoice
import com.example.apex.core.model.LauncherMode
import com.example.apex.core.model.LauncherNotificationItem
import com.example.apex.core.model.SystemSnapshot
import com.example.apex.core.model.TerminalLine
import com.example.apex.core.model.TerminalLineType
import com.example.apex.core.security.ApexCryptoManager
import com.example.apex.core.systeminfo.SystemMonitorRepository
import com.example.apex.engine.theme.ThemeRegistry
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

data class CommandSpec(
    val name: String,
    val category: String,
    val usage: String,
    val description: String
)

interface TerminalActionCallbacks {
    fun getApps(): List<AppInfo>
    fun getSystemSnapshot(): SystemSnapshot
    fun getNotifications(): List<LauncherNotificationItem>
    fun getHistoryCommands(): List<String>
    fun getAliases(): List<AliasEntity>
    fun getMacros(): List<MacroEntity>
    fun getNotesSummary(): List<String>
    fun getTasksSummary(): List<String>
    suspend fun launchApp(app: AppInfo): Boolean
    suspend fun setFavorite(pkg: String, favorite: Boolean)
    suspend fun setHidden(pkg: String, hidden: Boolean)
    fun requestUninstall(pkg: String): Boolean
    fun openSettingsIntent(action: String): Boolean
    fun openUrl(url: String): Boolean
    suspend fun addNote(title: String, content: String)
    suspend fun addTask(title: String)
    suspend fun setTheme(themeQuery: String): String?
    suspend fun setMode(mode: LauncherMode)
    suspend fun setFont(font: FontChoice)
    suspend fun setFontScale(scale: Float)
    suspend fun setAlias(alias: String, target: String)
    suspend fun switchWorkspace(query: String): String?
    suspend fun runMacro(macro: MacroEntity): String
    suspend fun resetLauncherDefaults()
    fun navigateTo(route: String)
    fun clearTerminal()
}

class TerminalCommandEngine {

    val allowlistedCommands: List<CommandSpec> = listOf(
        CommandSpec("help", "Core", "help [command]", "List commands or inspect documentation"),
        CommandSpec("apps", "Applications", "apps [--all|--recent|--favorites|--system]", "List discovered Android apps"),
        CommandSpec("search", "Applications", "search <query> | search web <query>", "Search apps or open web search"),
        CommandSpec("open", "Applications", "open <app>", "Launch an installed application"),
        CommandSpec("launch", "Applications", "launch <app>", "Alias for open <app>"),
        CommandSpec("info", "Applications", "info <app>", "Show package version, category, and install metadata"),
        CommandSpec("favorite", "Applications", "favorite <app>", "Pin app to favorites"),
        CommandSpec("unfavorite", "Applications", "unfavorite <app>", "Remove app from favorites"),
        CommandSpec("hide", "Applications", "hide <app>", "Hide app from Apex Launcher views"),
        CommandSpec("unhide", "Applications", "unhide <app>", "Restore hidden app to launcher"),
        CommandSpec("uninstall", "Applications", "uninstall <app>", "Open Android uninstall confirmation dialog"),
        CommandSpec("status", "System", "status", "Compact real-time hardware & network telemetry"),
        CommandSpec("sysinfo", "System", "sysinfo", "Detailed Android device & OS report"),
        CommandSpec("battery", "System", "battery", "Battery percentage, temp, voltage, and health"),
        CommandSpec("memory", "System", "memory", "Real RAM total/available/used statistics"),
        CommandSpec("storage", "System", "storage", "Internal storage capacity and usage"),
        CommandSpec("network", "System", "network", "Active transport, internet, and VPN status"),
        CommandSpec("ip", "System", "ip", "Show local device IPv4 address"),
        CommandSpec("uptime", "System", "uptime", "Show real elapsed device uptime"),
        CommandSpec("device", "System", "device", "Hardware model, manufacturer, and CPU ABIs"),
        CommandSpec("android", "System", "android", "Android version, SDK level, security patch"),
        CommandSpec("display", "System", "display", "Screen resolution, DPI, and refresh rate"),
        CommandSpec("permissions", "System", "permissions", "Open Permission Manager screen"),
        CommandSpec("notifications", "System", "notifications [--recent|--count]", "Inspect authorized notification summaries"),
        CommandSpec("home", "Navigation", "home", "Return to active home workspace"),
        CommandSpec("settings", "Navigation", "settings", "Open Android system settings"),
        CommandSpec("wifi", "Navigation", "wifi", "Open Android Wi-Fi settings"),
        CommandSpec("bluetooth", "Navigation", "bluetooth", "Open Android Bluetooth settings"),
        CommandSpec("display-settings", "Navigation", "display-settings", "Open Android display settings"),
        CommandSpec("battery-settings", "Navigation", "battery-settings", "Open Android battery settings"),
        CommandSpec("storage-settings", "Navigation", "storage-settings", "Open Android storage settings"),
        CommandSpec("developer-options", "Navigation", "developer-options", "Open Android Developer Options"),
        CommandSpec("app-settings", "Navigation", "app-settings", "Open Apex Launcher settings hub"),
        CommandSpec("note", "Productivity", "note add \"text\"", "Create a quick offline developer note"),
        CommandSpec("notes", "Productivity", "notes", "List recent notes or open Notes"),
        CommandSpec("task", "Productivity", "task add \"text\"", "Add a task to your offline checklist"),
        CommandSpec("tasks", "Productivity", "tasks", "List open tasks"),
        CommandSpec("calendar", "Productivity", "calendar", "Open offline Calendar agenda"),
        CommandSpec("timer", "Productivity", "timer", "Open Pomodoro & countdown timers"),
        CommandSpec("stopwatch", "Productivity", "stopwatch", "Open stopwatch module"),
        CommandSpec("focus", "Productivity", "focus", "Open distraction-free Focus Mode"),
        CommandSpec("dev", "Developer", "dev | toolbox | api | net", "Jump to Developer Dashboard, Toolbox, API Client, or Net Utils"),
        CommandSpec("toolbox", "Developer", "toolbox", "Open Offline Developer Toolbox"),
        CommandSpec("api", "Developer", "api", "Open OkHttp API Testing Client"),
        CommandSpec("net", "Developer", "net", "Open Network Diagnostics Dashboard"),
        CommandSpec("uuid", "Toolbox", "uuid", "Generate a random v4 UUID"),
        CommandSpec("base64", "Toolbox", "base64 <enc|dec> \"text\"", "Encode or decode Base64"),
        CommandSpec("sha256", "Toolbox", "sha256 \"text\"", "Compute SHA-256 hex digest"),
        CommandSpec("passgen", "Toolbox", "passgen [length]", "Generate cryptographically secure password"),
        CommandSpec("theme", "Customization", "theme list | theme set <name>", "List or switch among 20+ themes"),
        CommandSpec("mode", "Customization", "mode <terminal|vscode|cyberpunk|matrix|minimal|workstation|grid|soc>", "Switch launcher interface mode"),
        CommandSpec("workspace", "Customization", "workspace <name>", "Switch workspace profile"),
        CommandSpec("wallpaper", "Customization", "wallpaper change", "Open Full-Screen Wallpaper Studio"),
        CommandSpec("font", "Customization", "font <jetbrains|fira|space|inter>", "Change launcher font family"),
        CommandSpec("font-size", "Customization", "font-size <12..20>", "Scale launcher typography"),
        CommandSpec("alias", "Customization", "alias <name> \"command\"", "Create custom terminal command alias"),
        CommandSpec("history", "Core", "history", "Show recent terminal command history"),
        CommandSpec("clear", "Core", "clear", "Clear terminal output buffer"),
        CommandSpec("reset", "Customization", "reset", "Reset launcher preferences to defaults")
    )

    fun tokenize(raw: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var quoteChar = '"'
        for (ch in raw.trim()) {
            when {
                inQuotes -> {
                    if (ch == quoteChar) {
                        inQuotes = false
                    } else {
                        current.append(ch)
                    }
                }
                ch == '"' || ch == '\'' -> {
                    inQuotes = true
                    quoteChar = ch
                }
                ch.isWhitespace() -> {
                    if (current.isNotEmpty()) {
                        tokens.add(current.toString())
                        current.clear()
                    }
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) tokens.add(current.toString())
        return tokens
    }

    fun getSuggestions(input: String, apps: List<AppInfo>, aliases: List<AliasEntity>, macros: List<MacroEntity>): List<String> {
        val trimmed = input.trimStart()
        if (trimmed.isEmpty()) {
            return listOf("status", "apps --favorites", "theme list", "mode vscode", "help")
        }
        val parts = trimmed.split(Regex("\\s+"))
        if (parts.size == 1 && !input.endsWith(" ")) {
            val prefix = parts[0].lowercase()
            val cmdMatches = allowlistedCommands.map { it.name }.filter { it.startsWith(prefix) }
            val aliasMatches = aliases.map { it.alias }.filter { it.startsWith(prefix, ignoreCase = true) }
            val macroMatches = macros.filter { it.enabled }.map { it.commandTrigger }.filter { it.startsWith(prefix, ignoreCase = true) }
            return (cmdMatches + aliasMatches + macroMatches).distinct().take(8)
        }
        val cmd = parts[0].lowercase()
        val argPrefix = if (input.endsWith(" ")) "" else parts.last().lowercase()
        return when (cmd) {
            "open", "launch", "info", "favorite", "unfavorite", "hide", "unhide", "uninstall" -> {
                apps.filter { it.displayLabel.lowercase().contains(argPrefix) }
                    .take(6)
                    .map { "$cmd \"${it.displayLabel}\"" }
            }
            "theme" -> {
                if (parts.size <= 2 && !input.endsWith(" ")) {
                    listOf("theme list", "theme set matrix", "theme set cyberpunk", "theme set vscode", "theme set amoled")
                } else {
                    ThemeRegistry.builtInThemes
                        .filter { it.id.contains(argPrefix) || it.name.lowercase().contains(argPrefix) }
                        .take(6)
                        .map { "theme set ${it.id}" }
                }
            }
            "mode" -> LauncherMode.entries.filter { it.id.contains(argPrefix) || it.shortLabel.lowercase().contains(argPrefix) }
                .map { "mode ${it.id}" }
            else -> emptyList()
        }
    }

    suspend fun execute(rawInput: String, cb: TerminalActionCallbacks): List<TerminalLine> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return emptyList()

        val initialTokens = tokenize(trimmed)
        if (initialTokens.isEmpty()) return emptyList()

        // Check custom macro triggers first
        val matchingMacro = cb.getMacros().firstOrNull {
            it.enabled && it.commandTrigger.equals(initialTokens[0], ignoreCase = true)
        }
        if (matchingMacro != null) {
            val result = cb.runMacro(matchingMacro)
            return listOf(TerminalLine(text = "[MACRO:${matchingMacro.name}] $result", type = TerminalLineType.SUCCESS))
        }

        // Expand alias if defined
        val alias = cb.getAliases().firstOrNull { it.alias.equals(initialTokens[0], ignoreCase = true) }
        val resolvedInput = if (alias != null) {
            val remainder = if (initialTokens.size > 1) " " + initialTokens.drop(1).joinToString(" ") else ""
            alias.targetCommand + remainder
        } else {
            trimmed
        }

        val tokens = tokenize(resolvedInput)
        val cmd = tokens[0].lowercase()
        val args = tokens.drop(1)

        return when (cmd) {
            "help" -> handleHelp(args)
            "clear" -> {
                cb.clearTerminal()
                emptyList()
            }
            "history" -> {
                val hist = cb.getHistoryCommands().take(20)
                if (hist.isEmpty()) listOf(TerminalLine(text = "No command history yet.", type = TerminalLineType.INFO))
                else hist.mapIndexed { i, h -> TerminalLine(text = "${i + 1}. $h", type = TerminalLineType.OUTPUT) }
            }
            "apps" -> handleApps(args, cb.getApps())
            "search" -> handleSearch(args, cb)
            "open", "launch" -> handleOpenApp(args, cb)
            "info" -> handleAppInfo(args, cb.getApps())
            "favorite" -> handleToggleAppFlag(args, cb, flag = "favorite", value = true)
            "unfavorite" -> handleToggleAppFlag(args, cb, flag = "favorite", value = false)
            "hide" -> handleToggleAppFlag(args, cb, flag = "hide", value = true)
            "unhide" -> handleToggleAppFlag(args, cb, flag = "hide", value = false)
            "uninstall" -> handleUninstall(args, cb)
            "status" -> handleStatus(cb.getSystemSnapshot())
            "sysinfo" -> handleSysInfo(cb.getSystemSnapshot())
            "battery" -> handleBattery(cb.getSystemSnapshot())
            "memory" -> handleMemory(cb.getSystemSnapshot())
            "storage" -> handleStorage(cb.getSystemSnapshot())
            "network" -> handleNetwork(cb.getSystemSnapshot())
            "ip" -> listOf(TerminalLine(text = "LOCAL IPv4   ${cb.getSystemSnapshot().localIp}", type = TerminalLineType.SUCCESS))
            "uptime" -> listOf(TerminalLine(text = "UPTIME       ${cb.getSystemSnapshot().uptimeFormatted}", type = TerminalLineType.INFO))
            "device" -> {
                val s = cb.getSystemSnapshot()
                listOf(TerminalLine(text = "MODEL        ${s.manufacturer} ${s.model}\nCPU ABIs     ${s.cpuAbis}\nCORES        ${s.cpuCores}", type = TerminalLineType.OUTPUT))
            }
            "android" -> {
                val s = cb.getSystemSnapshot()
                listOf(TerminalLine(text = "ANDROID      ${s.androidVersion} (API ${s.sdkInt})\nPATCH        ${s.securityPatch}", type = TerminalLineType.OUTPUT))
            }
            "display" -> {
                val s = cb.getSystemSnapshot()
                listOf(TerminalLine(text = "RESOLUTION   ${s.screenResolution}\nDENSITY      ${s.screenDensityDpi} dpi\nREFRESH      ${s.refreshRateHz.toInt()} Hz", type = TerminalLineType.OUTPUT))
            }
            "permissions" -> {
                cb.navigateTo("settings_permissions")
                listOf(TerminalLine(text = "Opening Permission Manager...", type = TerminalLineType.SUCCESS))
            }
            "notifications" -> handleNotifications(args, cb.getNotifications())
            "home" -> {
                cb.navigateTo("home")
                listOf(TerminalLine(text = "Returned to Home Workspace.", type = TerminalLineType.INFO))
            }
            "settings" -> openSetting(cb, Settings.ACTION_SETTINGS, "Android Settings")
            "wifi" -> openSetting(cb, Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings")
            "bluetooth" -> openSetting(cb, Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth Settings")
            "display-settings" -> openSetting(cb, Settings.ACTION_DISPLAY_SETTINGS, "Display Settings")
            "battery-settings" -> openSetting(cb, Settings.ACTION_BATTERY_SAVER_SETTINGS, "Battery Settings")
            "storage-settings" -> openSetting(cb, Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "Storage Settings")
            "developer-options" -> openSetting(cb, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "Developer Options")
            "app-settings" -> {
                cb.navigateTo("settings_hub")
                listOf(TerminalLine(text = "Opening Apex Launcher Settings...", type = TerminalLineType.SUCCESS))
            }
            "note" -> {
                if (args.size >= 2 && args[0].equals("add", ignoreCase = true)) {
                    val content = args.drop(1).joinToString(" ")
                    cb.addNote(content.take(36), content)
                    listOf(TerminalLine(text = "[OK] Note saved offline: \"$content\"", type = TerminalLineType.SUCCESS))
                } else {
                    listOf(TerminalLine(text = "Usage: note add \"Complete API integration\"", type = TerminalLineType.WARNING))
                }
            }
            "notes" -> {
                val list = cb.getNotesSummary()
                if (list.isEmpty()) listOf(TerminalLine(text = "No notes saved. Use: note add \"...\"", type = TerminalLineType.INFO))
                else list.map { TerminalLine(text = "• $it", type = TerminalLineType.OUTPUT) }
            }
            "task" -> {
                if (args.size >= 2 && args[0].equals("add", ignoreCase = true)) {
                    val title = args.drop(1).joinToString(" ")
                    cb.addTask(title)
                    listOf(TerminalLine(text = "[OK] Task added: \"$title\"", type = TerminalLineType.SUCCESS))
                } else {
                    listOf(TerminalLine(text = "Usage: task add \"Deploy production build\"", type = TerminalLineType.WARNING))
                }
            }
            "tasks" -> {
                val list = cb.getTasksSummary()
                if (list.isEmpty()) listOf(TerminalLine(text = "All tasks complete. Use: task add \"...\"", type = TerminalLineType.SUCCESS))
                else list.map { TerminalLine(text = it, type = TerminalLineType.OUTPUT) }
            }
            "calendar" -> {
                cb.navigateTo("productivity_calendar")
                listOf(TerminalLine(text = "Opening Calendar Agenda...", type = TerminalLineType.SUCCESS))
            }
            "timer", "stopwatch" -> {
                cb.navigateTo("productivity_timers")
                listOf(TerminalLine(text = "Opening Timers & Stopwatch...", type = TerminalLineType.SUCCESS))
            }
            "focus" -> {
                cb.navigateTo("focus_mode")
                listOf(TerminalLine(text = "Opening Focus Mode...", type = TerminalLineType.SUCCESS))
            }
            "dev" -> {
                cb.navigateTo("dev_dashboard")
                listOf(TerminalLine(text = "Opening Developer Dashboard...", type = TerminalLineType.SUCCESS))
            }
            "toolbox" -> {
                cb.navigateTo("dev_toolbox")
                listOf(TerminalLine(text = "Opening Offline Developer Toolbox...", type = TerminalLineType.SUCCESS))
            }
            "api" -> {
                cb.navigateTo("api_client")
                listOf(TerminalLine(text = "Opening API Testing Client...", type = TerminalLineType.SUCCESS))
            }
            "net" -> {
                cb.navigateTo("network_utils")
                listOf(TerminalLine(text = "Opening Network Diagnostics...", type = TerminalLineType.SUCCESS))
            }
            "uuid" -> listOf(TerminalLine(text = UUID.randomUUID().toString(), type = TerminalLineType.SUCCESS))
            "base64" -> handleBase64(args)
            "sha256" -> {
                val text = args.joinToString(" ")
                if (text.isBlank()) listOf(TerminalLine(text = "Usage: sha256 \"hello\"", type = TerminalLineType.WARNING))
                else listOf(TerminalLine(text = ApexCryptoManager.sha256(text), type = TerminalLineType.SUCCESS))
            }
            "passgen" -> {
                val len = args.firstOrNull()?.toIntOrNull()?.coerceIn(8, 64) ?: 20
                listOf(TerminalLine(text = ApexCryptoManager.generateSecurePassword(len), type = TerminalLineType.SUCCESS))
            }
            "theme" -> handleTheme(args, cb)
            "mode" -> handleMode(args, cb)
            "workspace" -> {
                val q = args.joinToString(" ")
                if (q.isBlank()) {
                    cb.navigateTo("workspace_manager")
                    listOf(TerminalLine(text = "Opening Workspace Manager...", type = TerminalLineType.INFO))
                } else {
                    val switched = cb.switchWorkspace(q)
                    if (switched != null) listOf(TerminalLine(text = "[OK] Switched workspace to $switched", type = TerminalLineType.SUCCESS))
                    else listOf(TerminalLine(text = "Workspace '$q' not found.", type = TerminalLineType.ERROR))
                }
            }
            "wallpaper" -> {
                cb.navigateTo("wallpaper_studio")
                listOf(TerminalLine(text = "Opening Wallpaper Studio...", type = TerminalLineType.SUCCESS))
            }
            "font" -> handleFont(args, cb)
            "font-size" -> {
                val sz = args.firstOrNull()?.toFloatOrNull()
                if (sz == null || sz !in 10f..24f) {
                    listOf(TerminalLine(text = "Usage: font-size <10..24> (default 14)", type = TerminalLineType.WARNING))
                } else {
                    cb.setFontScale((sz / 14f).coerceIn(0.8f, 1.4f))
                    listOf(TerminalLine(text = "[OK] Font size set to ${sz.toInt()}sp", type = TerminalLineType.SUCCESS))
                }
            }
            "alias" -> {
                if (args.size < 2) {
                    val existing = cb.getAliases()
                    if (existing.isEmpty()) listOf(TerminalLine(text = "Usage: alias <name> \"target command\"", type = TerminalLineType.INFO))
                    else existing.map { TerminalLine(text = "alias ${it.alias}='${it.targetCommand}'", type = TerminalLineType.OUTPUT) }
                } else {
                    val name = args[0]
                    val target = args.drop(1).joinToString(" ")
                    cb.setAlias(name, target)
                    listOf(TerminalLine(text = "[OK] Alias registered: $name -> $target", type = TerminalLineType.SUCCESS))
                }
            }
            "reset" -> {
                cb.resetLauncherDefaults()
                listOf(TerminalLine(text = "[OK] Launcher preferences restored to safe defaults.", type = TerminalLineType.WARNING))
            }
            else -> {
                // Allow direct fuzzy app launch if command matches an app name exactly
                val exactApp = cb.getApps().firstOrNull { it.displayLabel.equals(trimmed, ignoreCase = true) }
                if (exactApp != null) {
                    val ok = cb.launchApp(exactApp)
                    if (ok) listOf(TerminalLine(text = "Launching ${exactApp.displayLabel}...", type = TerminalLineType.SUCCESS))
                    else listOf(TerminalLine(text = "Failed to launch ${exactApp.displayLabel}.", type = TerminalLineType.ERROR))
                } else {
                    listOf(
                        TerminalLine(
                            text = "Unknown allowlisted command: '$cmd'. Type 'help' to see available commands (arbitrary shell execution is disabled for security).",
                            type = TerminalLineType.ERROR
                        )
                    )
                }
            }
        }
    }

    private fun handleHelp(args: List<String>): List<TerminalLine> {
        if (args.isNotEmpty()) {
            val spec = allowlistedCommands.firstOrNull { it.name.equals(args[0], ignoreCase = true) }
            return if (spec != null) {
                listOf(TerminalLine(text = "${spec.name} [${spec.category}]\nUsage: ${spec.usage}\nInfo : ${spec.description}", type = TerminalLineType.INFO))
            } else {
                listOf(TerminalLine(text = "No help entry for '${args[0]}'.", type = TerminalLineType.ERROR))
            }
        }
        val grouped = allowlistedCommands.groupBy { it.category }
        return grouped.map { (cat, cmds) ->
            val list = cmds.joinToString(", ") { it.name }
            TerminalLine(text = "[$cat] $list", type = TerminalLineType.INFO)
        } + TerminalLine(text = "Tip: Run 'help <command>' for usage details.", type = TerminalLineType.OUTPUT)
    }

    private fun handleApps(args: List<String>, apps: List<AppInfo>): List<TerminalLine> {
        val flag = args.firstOrNull()?.lowercase()
        val filtered = when (flag) {
            "--all" -> apps
            "--favorites" -> apps.filter { it.isFavorite }
            "--recent" -> apps.filter { it.lastLaunchedAt > 0 }.sortedByDescending { it.lastLaunchedAt }.take(15)
            "--system" -> apps.filter { it.isSystemApp }
            else -> apps.filter { !it.isHidden }
        }
        if (filtered.isEmpty()) {
            return listOf(TerminalLine(text = "No matching apps found (${flag ?: "visible"}).", type = TerminalLineType.WARNING))
        }
        val header = TerminalLine(text = "Found ${filtered.size} apps (${flag ?: "visible"}):", type = TerminalLineType.SYSTEM_HEADER)
        val preview = filtered.take(25).map { app ->
            val fav = if (app.isFavorite) "★ " else "  "
            TerminalLine(text = "$fav${app.displayLabel.padEnd(20)} [${app.category.displayName}]", type = TerminalLineType.OUTPUT)
        }
        return listOf(header) + preview
    }

    private fun handleSearch(args: List<String>, cb: TerminalActionCallbacks): List<TerminalLine> {
        if (args.isEmpty()) return listOf(TerminalLine(text = "Usage: search <app> | search web <query>", type = TerminalLineType.WARNING))
        if (args[0].equals("web", ignoreCase = true)) {
            val q = args.drop(1).joinToString(" ")
            if (q.isBlank()) return listOf(TerminalLine(text = "Usage: search web <query>", type = TerminalLineType.WARNING))
            val encoded = URLEncoder.encode(q, "UTF-8")
            cb.openUrl("https://duckduckgo.com/?q=$encoded")
            return listOf(TerminalLine(text = "Opened web search for \"$q\".", type = TerminalLineType.SUCCESS))
        }
        val query = args.joinToString(" ").lowercase()
        val matches = cb.getApps().filter {
            it.displayLabel.lowercase().contains(query) || it.packageName.lowercase().contains(query)
        }.take(12)
        return if (matches.isEmpty()) {
            listOf(TerminalLine(text = "No installed apps match '$query'.", type = TerminalLineType.WARNING))
        } else {
            matches.map { TerminalLine(text = "${it.displayLabel}  (${it.packageName})", type = TerminalLineType.OUTPUT) }
        }
    }

    private suspend fun handleOpenApp(args: List<String>, cb: TerminalActionCallbacks): List<TerminalLine> {
        val query = args.joinToString(" ").trim()
        if (query.isBlank()) return listOf(TerminalLine(text = "Usage: open <app name>", type = TerminalLineType.WARNING))
        val target = findBestApp(query, cb.getApps())
            ?: return listOf(TerminalLine(text = "App '$query' not found on device.", type = TerminalLineType.ERROR))
        val ok = cb.launchApp(target)
        return if (ok) listOf(TerminalLine(text = "Launched ${target.displayLabel} (${target.packageName})", type = TerminalLineType.SUCCESS))
        else listOf(TerminalLine(text = "Unable to launch ${target.displayLabel}.", type = TerminalLineType.ERROR))
    }

    private fun handleAppInfo(args: List<String>, apps: List<AppInfo>): List<TerminalLine> {
        val query = args.joinToString(" ").trim()
        val app = findBestApp(query, apps)
            ?: return listOf(TerminalLine(text = "App '$query' not found.", type = TerminalLineType.ERROR))
        val text = buildString {
            appendLine("APP          ${app.displayLabel}")
            appendLine("PACKAGE      ${app.packageName}")
            appendLine("VERSION      ${app.versionName.ifBlank { "Unknown" }}")
            appendLine("CATEGORY     ${app.category.displayName}")
            appendLine("SYSTEM APP   ${app.isSystemApp}")
            appendLine("LAUNCHES     ${app.launchCount}")
        }.trim()
        return listOf(TerminalLine(text = text, type = TerminalLineType.INFO))
    }

    private suspend fun handleToggleAppFlag(args: List<String>, cb: TerminalActionCallbacks, flag: String, value: Boolean): List<TerminalLine> {
        val query = args.joinToString(" ").trim()
        val app = findBestApp(query, cb.getApps())
            ?: return listOf(TerminalLine(text = "App '$query' not found.", type = TerminalLineType.ERROR))
        if (flag == "favorite") cb.setFavorite(app.packageName, value)
        else cb.setHidden(app.packageName, value)
        val verb = when {
            flag == "favorite" && value -> "pinned to favorites"
            flag == "favorite" && !value -> "removed from favorites"
            value -> "hidden from launcher views (still installed in Android)"
            else -> "restored to launcher views"
        }
        return listOf(TerminalLine(text = "[OK] ${app.displayLabel} $verb.", type = TerminalLineType.SUCCESS))
    }

    private fun handleUninstall(args: List<String>, cb: TerminalActionCallbacks): List<TerminalLine> {
        val query = args.joinToString(" ").trim()
        val app = findBestApp(query, cb.getApps())
            ?: return listOf(TerminalLine(text = "App '$query' not found.", type = TerminalLineType.ERROR))
        val ok = cb.requestUninstall(app.packageName)
        return if (ok) listOf(TerminalLine(text = "Opened Android uninstall confirmation for ${app.displayLabel}.", type = TerminalLineType.WARNING))
        else listOf(TerminalLine(text = "Could not open uninstall dialog for ${app.packageName}.", type = TerminalLineType.ERROR))
    }

    private fun handleStatus(s: SystemSnapshot): List<TerminalLine> {
        val memStr = "${SystemMonitorRepository.formatBytes(s.usedRamBytes)} / ${SystemMonitorRepository.formatBytes(s.totalRamBytes)}"
        val stoStr = "${SystemMonitorRepository.formatBytes(s.usedStorageBytes)} / ${SystemMonitorRepository.formatBytes(s.totalStorageBytes)}"
        val text = buildString {
            appendLine("DEVICE       ${s.manufacturer} ${s.model} (Android ${s.androidVersion})")
            appendLine("BATTERY      ${s.batteryPercent}% (${if (s.isCharging) "Charging - ${s.powerSource}" else s.powerSource})")
            appendLine("MEMORY       $memStr")
            appendLine("STORAGE      $stoStr")
            appendLine("NETWORK      ${s.networkType}${if (s.isVpnActive) " [VPN]" else ""}")
            appendLine("LOCAL IP     ${s.localIp}")
            appendLine("UPTIME       ${s.uptimeFormatted}")
        }.trim()
        return listOf(TerminalLine(text = text, type = TerminalLineType.OUTPUT))
    }

    private fun handleSysInfo(s: SystemSnapshot): List<TerminalLine> {
        val text = buildString {
            appendLine("MANUFACTURER ${s.manufacturer}")
            appendLine("MODEL        ${s.model}")
            appendLine("ANDROID      ${s.androidVersion} (API ${s.sdkInt})")
            appendLine("PATCH        ${s.securityPatch}")
            appendLine("CPU ABIs     ${s.cpuAbis} (${s.cpuCores} cores)")
            appendLine("THERMAL      ${s.thermalStatus}")
            appendLine("DISPLAY      ${s.screenResolution} @ ${s.refreshRateHz.toInt()}Hz (${s.screenDensityDpi}dpi)")
            appendLine("APP HEAP     ${s.appMemoryMb} MB")
        }.trim()
        return listOf(TerminalLine(text = text, type = TerminalLineType.INFO))
    }

    private fun handleBattery(s: SystemSnapshot): List<TerminalLine> {
        val text = "LEVEL        ${s.batteryPercent}%\nSOURCE       ${s.powerSource}\nTEMP         ${s.batteryTempC} °C\nVOLTAGE      ${s.batteryVoltageMv} mV\nHEALTH       ${s.batteryHealth}\nSAVER        ${if (s.isBatterySaver) "Active" else "Off"}"
        return listOf(TerminalLine(text = text, type = TerminalLineType.OUTPUT))
    }

    private fun handleMemory(s: SystemSnapshot): List<TerminalLine> {
        val text = "TOTAL RAM    ${SystemMonitorRepository.formatBytes(s.totalRamBytes)}\nUSED RAM     ${SystemMonitorRepository.formatBytes(s.usedRamBytes)}\nFREE RAM     ${SystemMonitorRepository.formatBytes(s.availRamBytes)}\nLOW MEMORY   ${s.isLowMemory}\nLAUNCHER     ${s.appMemoryMb} MB"
        return listOf(TerminalLine(text = text, type = TerminalLineType.OUTPUT))
    }

    private fun handleStorage(s: SystemSnapshot): List<TerminalLine> {
        val text = "TOTAL        ${SystemMonitorRepository.formatBytes(s.totalStorageBytes)}\nUSED         ${SystemMonitorRepository.formatBytes(s.usedStorageBytes)}\nAVAILABLE    ${SystemMonitorRepository.formatBytes(s.availStorageBytes)}"
        return listOf(TerminalLine(text = text, type = TerminalLineType.OUTPUT))
    }

    private fun handleNetwork(s: SystemSnapshot): List<TerminalLine> {
        val text = "TRANSPORT    ${s.networkType}\nINTERNET     ${if (s.hasInternet) "Validated" else "Unavailable"}\nVPN ACTIVE   ${s.isVpnActive}\nLOCAL IP     ${s.localIp}\nAPP RX/TX    ${SystemMonitorRepository.formatBytes(s.rxBytes)} / ${SystemMonitorRepository.formatBytes(s.txBytes)}"
        return listOf(TerminalLine(text = text, type = TerminalLineType.OUTPUT))
    }

    private fun handleNotifications(args: List<String>, notifs: List<LauncherNotificationItem>): List<TerminalLine> {
        val flag = args.firstOrNull()?.lowercase()
        if (flag == "--count") {
            return listOf(TerminalLine(text = "Active notifications: ${notifs.size}", type = TerminalLineType.INFO))
        }
        if (notifs.isEmpty()) {
            return listOf(TerminalLine(text = "No active notifications (or Notification Access not yet granted).", type = TerminalLineType.INFO))
        }
        val list = if (flag == "--recent") notifs.take(5) else notifs.take(15)
        return list.map { TerminalLine(text = "[${it.appName}] ${it.title}: ${it.preview}", type = TerminalLineType.OUTPUT) }
    }

    private fun handleBase64(args: List<String>): List<TerminalLine> {
        if (args.size < 2) return listOf(TerminalLine(text = "Usage: base64 <enc|dec> \"text\"", type = TerminalLineType.WARNING))
        val op = args[0].lowercase()
        val data = args.drop(1).joinToString(" ")
        return when (op) {
            "enc", "encode" -> {
                val out = Base64.encodeToString(data.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
                listOf(TerminalLine(text = out, type = TerminalLineType.SUCCESS))
            }
            "dec", "decode" -> {
                val out = runCatching { String(Base64.decode(data, Base64.DEFAULT), StandardCharsets.UTF_8) }
                    .getOrElse { "Invalid Base64 input." }
                listOf(TerminalLine(text = out, type = TerminalLineType.SUCCESS))
            }
            else -> listOf(TerminalLine(text = "Specify 'enc' or 'dec'.", type = TerminalLineType.WARNING))
        }
    }

    private suspend fun handleTheme(args: List<String>, cb: TerminalActionCallbacks): List<TerminalLine> {
        if (args.isEmpty() || args[0].equals("list", ignoreCase = true)) {
            val lines = ThemeRegistry.builtInThemes.chunked(3).map { chunk ->
                TerminalLine(text = chunk.joinToString(" | ") { it.id }, type = TerminalLineType.INFO)
            }
            return listOf(TerminalLine(text = "Built-in themes (${ThemeRegistry.builtInThemes.size}):", type = TerminalLineType.SYSTEM_HEADER)) + lines
        }
        if (args[0].equals("set", ignoreCase = true) && args.size >= 2) {
            val target = args.drop(1).joinToString(" ")
            val applied = cb.setTheme(target)
            return if (applied != null) listOf(TerminalLine(text = "[OK] Theme applied: $applied", type = TerminalLineType.SUCCESS))
            else listOf(TerminalLine(text = "Theme '$target' not found. Run 'theme list'.", type = TerminalLineType.ERROR))
        }
        return listOf(TerminalLine(text = "Usage: theme list | theme set <id>", type = TerminalLineType.WARNING))
    }

    private suspend fun handleMode(args: List<String>, cb: TerminalActionCallbacks): List<TerminalLine> {
        val q = args.firstOrNull()?.lowercase()
        val matched = when (q) {
            "terminal", "linux", "linux_terminal" -> LauncherMode.LINUX_TERMINAL
            "vscode", "ide" -> LauncherMode.VSCODE_WORKSPACE
            "cyberpunk", "hud" -> LauncherMode.CYBERPUNK_HUD
            "matrix" -> LauncherMode.MATRIX_TERMINAL
            "minimal" -> LauncherMode.MINIMAL_DEVELOPER
            "workstation", "pro" -> LauncherMode.PROFESSIONAL_WORKSTATION
            "grid", "classic", "classic_grid" -> LauncherMode.CLASSIC_GRID
            "soc", "cyber", "security" -> LauncherMode.CYBERSECURITY_SOC
            else -> null
        }
        return if (matched != null) {
            cb.setMode(matched)
            listOf(TerminalLine(text = "[OK] Switched home mode to ${matched.displayName}.", type = TerminalLineType.SUCCESS))
        } else {
            val list = LauncherMode.entries.joinToString(", ") { it.id }
            listOf(TerminalLine(text = "Modes: $list", type = TerminalLineType.INFO))
        }
    }

    private suspend fun handleFont(args: List<String>, cb: TerminalActionCallbacks): List<TerminalLine> {
        val q = args.firstOrNull()?.lowercase()
        val choice = when {
            q == null -> null
            q.contains("jet") || q == "monospace" -> FontChoice.JETBRAINS_MONO
            q.contains("fira") -> FontChoice.FIRA_CODE
            q.contains("space") -> FontChoice.SPACE_GROTESK
            q.contains("inter") -> FontChoice.INTER
            else -> null
        }
        return if (choice != null) {
            cb.setFont(choice)
            listOf(TerminalLine(text = "[OK] Font set to ${choice.displayName}", type = TerminalLineType.SUCCESS))
        } else {
            listOf(TerminalLine(text = "Available fonts: jetbrains, fira, space, inter", type = TerminalLineType.INFO))
        }
    }

    private fun openSetting(cb: TerminalActionCallbacks, action: String, label: String): List<TerminalLine> {
        val ok = cb.openSettingsIntent(action)
        return if (ok) listOf(TerminalLine(text = "Opened $label.", type = TerminalLineType.SUCCESS))
        else listOf(TerminalLine(text = "$label not supported on this device.", type = TerminalLineType.ERROR))
    }

    private fun findBestApp(query: String, apps: List<AppInfo>): AppInfo? {
        val q = query.lowercase()
        return apps.firstOrNull { it.displayLabel.equals(q, ignoreCase = true) }
            ?: apps.firstOrNull { it.displayLabel.lowercase().startsWith(q) }
            ?: apps.firstOrNull { it.displayLabel.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }
}
