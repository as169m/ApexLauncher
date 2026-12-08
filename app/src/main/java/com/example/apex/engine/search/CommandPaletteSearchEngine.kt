package com.example.apex.engine.search

import com.example.apex.core.database.BookmarkEntity
import com.example.apex.core.database.MacroEntity
import com.example.apex.core.database.NoteEntity
import com.example.apex.core.database.ProjectEntity
import com.example.apex.core.database.TaskEntity
import com.example.apex.core.model.AppInfo

enum class PaletteResultCategory(val label: String) {
    APP("Applications"),
    ACTION("Quick Actions"),
    COMMAND("Terminal Commands"),
    MACRO("Macros"),
    PROJECT("Projects"),
    TASK("Tasks"),
    NOTE("Notes"),
    BOOKMARK("Bookmarks")
}

data class PaletteSearchItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: PaletteResultCategory,
    val score: Int,
    val payload: String
)

object CommandPaletteSearchEngine {

    private val builtInActions = listOf(
        Triple("route:theme_studio", "Change Theme / Theme Designer", "20+ developer themes & live HEX editor"),
        Triple("route:wallpaper_studio", "Wallpaper & Live Animation Studio", "Wallpapers, Photo Picker, Matrix & Cyber canvases"),
        Triple("route:workspace_manager", "Switch or Manage Workspaces", "8 independent launcher profiles"),
        Triple("route:home_editor", "Edit Home Screen Layout", "Grid size, widgets, and icon styles"),
        Triple("route:widgets_hub", "System & Android Widgets", "Built-in widgets & AppWidgetHost"),
        Triple("route:dev_dashboard", "Open Developer Dashboard", "Projects, repo links & deadlines"),
        Triple("route:dev_toolbox", "Open Developer Toolbox", "Base64, JSON, Regex, SHA-256, JWT, Passgen"),
        Triple("route:api_client", "Open API Testing Client", "HTTP/HTTPS client with headers & auth"),
        Triple("route:network_utils", "Open Network Diagnostics", "DNS, TLS cert inspector, HTTP ping"),
        Triple("route:system_monitor", "Open System Monitor", "Real-time battery, RAM, storage & thermal"),
        Triple("route:notifications_center", "Open Notification Dashboard", "Privacy-redacted notification summaries"),
        Triple("route:usage_stats", "Open App Usage Dashboard", "Daily & weekly usage statistics"),
        Triple("route:focus_mode", "Open Focus Mode", "Distraction-free launcher & Pomodoro"),
        Triple("route:productivity_hub", "Open Notes, Tasks, Calendar & Timers", "Offline developer productivity suite"),
        Triple("route:macros_editor", "Custom Commands & Macros", "Visual workflow automation builder"),
        Triple("route:settings_hub", "Launcher Settings & Backup", "Gestures, Dock, Icons, Privacy & SAF Backup"),
        Triple("cmd:status", "Show System Status", "Run status telemetry command"),
        Triple("cmd:wifi", "Open Wi-Fi Settings", "Android system Wi-Fi settings"),
        Triple("cmd:developer-options", "Open Developer Options", "Android developer settings")
    )

    fun search(
        query: String,
        apps: List<AppInfo>,
        notes: List<NoteEntity>,
        tasks: List<TaskEntity>,
        projects: List<ProjectEntity>,
        bookmarks: List<BookmarkEntity>,
        macros: List<MacroEntity>
    ): List<PaletteSearchItem> {
        val q = query.trim().lowercase().removePrefix(">").trim()
        val results = mutableListOf<PaletteSearchItem>()

        // Quick actions
        builtInActions.forEach { (payload, title, sub) ->
            val score = fuzzyScore(q, "$title $sub")
            if (q.isEmpty() || score > 0) {
                results.add(
                    PaletteSearchItem(
                        id = payload,
                        title = title,
                        subtitle = sub,
                        category = if (payload.startsWith("cmd:")) PaletteResultCategory.COMMAND else PaletteResultCategory.ACTION,
                        score = score + if (q.isEmpty()) 20 else 0,
                        payload = payload
                    )
                )
            }
        }

        // Apps
        apps.filter { !it.isHidden }.forEach { app ->
            val score = fuzzyScore(q, "${app.displayLabel} ${app.packageName} ${app.category.displayName}")
            if (q.isEmpty() && (app.isFavorite || app.launchCount > 0)) {
                results.add(
                    PaletteSearchItem(
                        id = "app:${app.packageName}",
                        title = app.displayLabel,
                        subtitle = app.category.displayName,
                        category = PaletteResultCategory.APP,
                        score = 40 + app.launchCount.coerceAtMost(30) + if (app.isFavorite) 20 else 0,
                        payload = "app:${app.packageName}"
                    )
                )
            } else if (q.isNotEmpty() && score > 0) {
                results.add(
                    PaletteSearchItem(
                        id = "app:${app.packageName}",
                        title = app.displayLabel,
                        subtitle = "${app.category.displayName} • ${app.packageName}",
                        category = PaletteResultCategory.APP,
                        score = score + 15 + if (app.isFavorite) 10 else 0,
                        payload = "app:${app.packageName}"
                    )
                )
            }
        }

        // Macros
        macros.filter { it.enabled }.forEach { m ->
            val score = fuzzyScore(q, "${m.name} ${m.commandTrigger}")
            if (q.isEmpty() || score > 0) {
                results.add(
                    PaletteSearchItem(
                        id = "macro:${m.id}",
                        title = "Run Macro: ${m.name}",
                        subtitle = "Trigger: ${m.commandTrigger}",
                        category = PaletteResultCategory.MACRO,
                        score = score + 12,
                        payload = "macro:${m.id}"
                    )
                )
            }
        }

        if (q.isNotEmpty()) {
            projects.forEach { p ->
                val score = fuzzyScore(q, "${p.name} ${p.techStack} ${p.description}")
                if (score > 0) {
                    results.add(
                        PaletteSearchItem(
                            id = "project:${p.id}",
                            title = p.name,
                            subtitle = "${p.techStack} • ${p.status}",
                            category = PaletteResultCategory.PROJECT,
                            score = score,
                            payload = "route:dev_dashboard"
                        )
                    )
                }
            }
            tasks.forEach { t ->
                val score = fuzzyScore(q, t.title)
                if (score > 0) {
                    results.add(
                        PaletteSearchItem(
                            id = "task:${t.id}",
                            title = t.title,
                            subtitle = "Task • ${t.priority}${if (t.isCompleted) " (Done)" else ""}",
                            category = PaletteResultCategory.TASK,
                            score = score,
                            payload = "route:productivity_hub"
                        )
                    )
                }
            }
            notes.filter { !it.isPrivate }.forEach { n ->
                val score = fuzzyScore(q, "${n.title} ${n.tagsCsv}")
                if (score > 0) {
                    results.add(
                        PaletteSearchItem(
                            id = "note:${n.id}",
                            title = n.title,
                            subtitle = n.content.take(50).replace("\n", " "),
                            category = PaletteResultCategory.NOTE,
                            score = score,
                            payload = "route:productivity_hub"
                        )
                    )
                }
            }
            bookmarks.forEach { b ->
                val score = fuzzyScore(q, "${b.title} ${b.url} ${b.category}")
                if (score > 0) {
                    results.add(
                        PaletteSearchItem(
                            id = "bookmark:${b.id}",
                            title = b.title,
                            subtitle = b.url,
                            category = PaletteResultCategory.BOOKMARK,
                            score = score,
                            payload = "url:${b.url}"
                        )
                    )
                }
            }
        }

        return results.sortedByDescending { it.score }.take(30)
    }

    fun fuzzyScore(query: String, target: String): Int {
        if (query.isEmpty()) return 10
        val t = target.lowercase()
        if (t == query) return 100
        if (t.startsWith(query)) return 85
        if (t.contains(query)) return 65
        var qi = 0
        var consecutive = 0
        var maxConsecutive = 0
        for (ch in t) {
            if (qi < query.length && ch == query[qi]) {
                qi++
                consecutive++
                if (consecutive > maxConsecutive) maxConsecutive = consecutive
            } else {
                consecutive = 0
            }
        }
        return if (qi == query.length) 25 + maxConsecutive * 5 else 0
    }
}
