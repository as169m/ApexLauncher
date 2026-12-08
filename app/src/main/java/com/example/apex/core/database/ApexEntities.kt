package com.example.apex.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "app_overrides")
data class AppOverrideEntity(
    @PrimaryKey val packageName: String,
    val customLabel: String? = null,
    val customCategory: String? = null,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isPrivate: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L
)

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val modeId: String,
    val themeId: String,
    val wallpaperPresetId: String,
    val animationTypeId: String,
    val dockPosition: String,
    val scheduleHint: String = "Manual",
    val isBuiltIn: Boolean = false
)

@Entity(
    tableName = "home_items",
    indices = [Index(value = ["workspaceId"])]
)
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workspaceId: String,
    val pageIndex: Int = 0,
    val row: Int = 0,
    val col: Int = 0,
    val itemType: String, // APP, FOLDER, BUILTIN_WIDGET
    val packageName: String? = null,
    val label: String = "",
    val widgetType: String? = null,
    val widgetStyle: String? = null,
    val folderPackagesCsv: String = ""
)

@Entity(
    tableName = "widget_instances",
    indices = [Index(value = ["workspaceId"])]
)
data class WidgetInstanceEntity(
    @PrimaryKey val appWidgetId: Int,
    val workspaceId: String,
    val providerComponent: String,
    val label: String,
    val spanX: Int = 4,
    val spanY: Int = 2,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_themes")
data class CustomThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val jsonPayload: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val isMarkdown: Boolean = true,
    val isCodeSnippet: Boolean = false,
    val language: String = "kotlin",
    val isPinned: Boolean = false,
    val isPrivate: Boolean = false,
    val tagsCsv: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH, CRITICAL
    val dueDateText: String = "",
    val projectId: Long? = null,
    val recurringRule: String = "NONE",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(tableName = "developer_projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val techStack: String,
    val repoUrl: String = "",
    val prodUrl: String = "",
    val devUrl: String = "",
    val docsUrl: String = "",
    val hostingUrl: String = "",
    val status: String = "ACTIVE", // ACTIVE, IN_REVIEW, DEPLOYED, PAUSED
    val deadline: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val category: String = "Documentation",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "terminal_history")
data class TerminalHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val command: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "terminal_aliases")
data class AliasEntity(
    @PrimaryKey val alias: String,
    val targetCommand: String
)

@Entity(tableName = "macros")
data class MacroEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val commandTrigger: String,
    val actionsJson: String, // JSON array of {type, value}
    val enabled: Boolean = true,
    val requireConfirmation: Boolean = false,
    val lastRunAt: Long? = null
)

@Entity(tableName = "api_history")
data class ApiHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    val collection: String = "History",
    val method: String,
    val url: String,
    val headersJson: String = "{}",
    val body: String = "",
    val statusCode: Int,
    val latencyMs: Long,
    val responseSnippet: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val durationMinutes: Int,
    val completed: Boolean,
    val startedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "diagnostic_logs")
data class DiagnosticLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val level: String, // INFO, WARN, ERROR
    val tag: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)
