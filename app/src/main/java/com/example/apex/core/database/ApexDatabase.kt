package com.example.apex.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AppOverrideEntity::class,
        WorkspaceEntity::class,
        HomeItemEntity::class,
        WidgetInstanceEntity::class,
        CustomThemeEntity::class,
        NoteEntity::class,
        TaskEntity::class,
        ProjectEntity::class,
        BookmarkEntity::class,
        TerminalHistoryEntity::class,
        AliasEntity::class,
        MacroEntity::class,
        ApiHistoryEntity::class,
        FocusSessionEntity::class,
        DiagnosticLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ApexDatabase : RoomDatabase() {
    abstract fun appOverrideDao(): AppOverrideDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun homeItemDao(): HomeItemDao
    abstract fun widgetInstanceDao(): WidgetInstanceDao
    abstract fun customThemeDao(): CustomThemeDao
    abstract fun productivityDao(): ProductivityDao
    abstract fun terminalAndMacroDao(): TerminalAndMacroDao
    abstract fun apiAndDiagnosticsDao(): ApiAndDiagnosticsDao

    companion object {
        @Volatile
        private var INSTANCE: ApexDatabase? = null

        fun getInstance(context: Context): ApexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ApexDatabase::class.java,
                    "apex_launcher.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
