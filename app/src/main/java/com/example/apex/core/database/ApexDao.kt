package com.example.apex.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppOverrideDao {
    @Query("SELECT * FROM app_overrides")
    fun observeAll(): Flow<List<AppOverrideEntity>>

    @Query("SELECT * FROM app_overrides WHERE packageName = :pkg")
    suspend fun getByPackage(pkg: String): AppOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppOverrideEntity)

    @Query("SELECT * FROM app_overrides")
    suspend fun getAllOnce(): List<AppOverrideEntity>
}

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces")
    suspend fun getAllOnce(): List<WorkspaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(workspace: WorkspaceEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(workspaces: List<WorkspaceEntity>)

    @Query("DELETE FROM workspaces WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: String)
}

@Dao
interface HomeItemDao {
    @Query("SELECT * FROM home_items WHERE workspaceId = :workspaceId ORDER BY pageIndex, row, col")
    fun observeForWorkspace(workspaceId: String): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_items")
    suspend fun getAllOnce(): List<HomeItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: HomeItemEntity): Long

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM home_items WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspace(workspaceId: String)
}

@Dao
interface WidgetInstanceDao {
    @Query("SELECT * FROM widget_instances WHERE workspaceId = :workspaceId ORDER BY createdAt ASC")
    fun observeForWorkspace(workspaceId: String): Flow<List<WidgetInstanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(widget: WidgetInstanceEntity)

    @Query("DELETE FROM widget_instances WHERE appWidgetId = :appWidgetId")
    suspend fun deleteById(appWidgetId: Int)
}

@Dao
interface CustomThemeDao {
    @Query("SELECT * FROM custom_themes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CustomThemeEntity>>

    @Query("SELECT * FROM custom_themes")
    suspend fun getAllOnce(): List<CustomThemeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(theme: CustomThemeEntity)

    @Query("DELETE FROM custom_themes WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ProductivityDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getNotesOnce(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity): Long

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, createdAt DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getTasksOnce(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("SELECT * FROM developer_projects ORDER BY createdAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM developer_projects")
    suspend fun getProjectsOnce(): List<ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity): Long

    @Query("DELETE FROM developer_projects WHERE id = :id")
    suspend fun deleteProject(id: Long)

    @Query("SELECT * FROM bookmarks ORDER BY category ASC, createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks")
    suspend fun getBookmarksOnce(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC LIMIT 50")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long
}

@Dao
interface TerminalAndMacroDao {
    @Query("SELECT * FROM terminal_history ORDER BY timestamp DESC LIMIT 150")
    fun observeHistory(): Flow<List<TerminalHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: TerminalHistoryEntity)

    @Query("DELETE FROM terminal_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM terminal_aliases ORDER BY alias ASC")
    fun observeAliases(): Flow<List<AliasEntity>>

    @Query("SELECT * FROM terminal_aliases")
    suspend fun getAliasesOnce(): List<AliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlias(alias: AliasEntity)

    @Query("DELETE FROM terminal_aliases WHERE alias = :alias")
    suspend fun deleteAlias(alias: String)

    @Query("SELECT * FROM macros ORDER BY name ASC")
    fun observeMacros(): Flow<List<MacroEntity>>

    @Query("SELECT * FROM macros")
    suspend fun getMacrosOnce(): List<MacroEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMacro(macro: MacroEntity): Long

    @Query("DELETE FROM macros WHERE id = :id")
    suspend fun deleteMacro(id: Long)
}

@Dao
interface ApiAndDiagnosticsDao {
    @Query("SELECT * FROM api_history ORDER BY timestamp DESC LIMIT 100")
    fun observeApiHistory(): Flow<List<ApiHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApiHistory(entry: ApiHistoryEntity): Long

    @Query("DELETE FROM api_history WHERE id = :id")
    suspend fun deleteApiHistory(id: Long)

    @Query("SELECT * FROM diagnostic_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeLogs(): Flow<List<DiagnosticLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DiagnosticLogEntity)

    @Query("DELETE FROM diagnostic_logs")
    suspend fun clearLogs()
}
