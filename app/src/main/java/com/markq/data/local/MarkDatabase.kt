package com.markq.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = Migration(1, 2) { db: SupportSQLiteDatabase ->
    db.execSQL("ALTER TABLE entries ADD COLUMN color TEXT")
}

val MIGRATION_2_3 = Migration(2, 3) { db: SupportSQLiteDatabase ->
    db.execSQL("ALTER TABLE entries ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
}

val MIGRATION_3_4 = Migration(3, 4) { db: SupportSQLiteDatabase ->
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS templates (
            id TEXT NOT NULL PRIMARY KEY,
            name TEXT NOT NULL,
            text TEXT NOT NULL,
            color TEXT,
            tags TEXT NOT NULL,
            createdAt INTEGER NOT NULL,
            contentUpdatedAt INTEGER NOT NULL,
            statusUpdatedAt INTEGER NOT NULL,
            createdBy TEXT NOT NULL,
            updatedBy TEXT NOT NULL,
            deleted INTEGER NOT NULL,
            deletedBy TEXT,
            deletedAt INTEGER,
            dirty INTEGER NOT NULL,
            remoteEtag TEXT
        )
        """.trimIndent(),
    )
}

val MIGRATION_4_5 = Migration(4, 5) { db: SupportSQLiteDatabase ->
    db.execSQL("ALTER TABLE entries ADD COLUMN latitude REAL")
    db.execSQL("ALTER TABLE entries ADD COLUMN longitude REAL")
    db.execSQL("ALTER TABLE entries ADD COLUMN placeName TEXT")
}

val MIGRATION_5_6 = Migration(5, 6) { db: SupportSQLiteDatabase ->
    db.execSQL("ALTER TABLE entries ADD COLUMN targetAt INTEGER")
    db.execSQL("ALTER TABLE entries ADD COLUMN showOccurredOnTimetable INTEGER NOT NULL DEFAULT 0")
    db.execSQL("ALTER TABLE entries ADD COLUMN showTargetOnTimetable INTEGER NOT NULL DEFAULT 0")
    db.execSQL("ALTER TABLE entries ADD COLUMN scope TEXT NOT NULL DEFAULT 'shared'")
    db.execSQL("ALTER TABLE entries ADD COLUMN syncedScope TEXT")
    db.execSQL("UPDATE entries SET syncedScope = 'shared' WHERE remoteEtag IS NOT NULL")
}

val MIGRATION_6_7 = Migration(6, 7) { db: SupportSQLiteDatabase ->
    db.execSQL("ALTER TABLE entries ADD COLUMN remindOnTarget INTEGER NOT NULL DEFAULT 0")
}

@Database(
    entities = [EntryEntity::class, AttachmentEntity::class, SyncCursorEntity::class, TemplateEntity::class],
    version = 7,
    exportSchema = false,
)
abstract class MarkDatabase : RoomDatabase() {
    abstract fun entries(): EntryDao
    abstract fun attachments(): AttachmentDao
    abstract fun templates(): TemplateDao
    abstract fun cursors(): CursorDao
}
