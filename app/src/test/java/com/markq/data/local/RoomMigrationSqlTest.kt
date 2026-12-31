package com.markq.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.sql.DriverManager

class RoomMigrationSqlTest {
    @Test
    fun markqV6UpgradeKeepsEntriesAndAddsReminderColumn() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            conn.createStatement().use { st ->
                st.execute(
                    """
                    CREATE TABLE entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        occurredAt INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        contentUpdatedAt INTEGER NOT NULL,
                        statusUpdatedAt INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        createdBy TEXT NOT NULL,
                        updatedBy TEXT NOT NULL,
                        completed INTEGER NOT NULL,
                        completedBy TEXT,
                        completedAt INTEGER,
                        deleted INTEGER NOT NULL,
                        deletedBy TEXT,
                        deletedAt INTEGER,
                        color TEXT,
                        tags TEXT NOT NULL,
                        latitude REAL,
                        longitude REAL,
                        placeName TEXT,
                        dirty INTEGER NOT NULL,
                        remoteEtag TEXT,
                        targetAt INTEGER,
                        showOccurredOnTimetable INTEGER NOT NULL,
                        showTargetOnTimetable INTEGER NOT NULL,
                        scope TEXT NOT NULL,
                        syncedScope TEXT
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO entries VALUES (
                        'keep-1', 1, 1, 1, 1, 'hello', 'ada', 'ada',
                        0, NULL, NULL, 0, NULL, NULL, '#5B8DEF', 'work',
                        NULL, NULL, NULL, 0, 'etag', 99, 1, 1, 'shared', 'shared'
                    )
                    """.trimIndent(),
                )
                st.execute("ALTER TABLE entries ADD COLUMN remindOnTarget INTEGER NOT NULL DEFAULT 0")
                st.executeQuery("SELECT id, text, targetAt, remindOnTarget, scope FROM entries").use { rs ->
                    assertTrue(rs.next())
                    assertEquals("keep-1", rs.getString("id"))
                    assertEquals("hello", rs.getString("text"))
                    assertEquals(99, rs.getInt("targetAt"))
                    assertEquals(0, rs.getInt("remindOnTarget"))
                    assertEquals("shared", rs.getString("scope"))
                }
            }
        }
    }

    @Test
    fun kcbV9UpgradeKeepsExamsAndAddsSourceColumns() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            conn.createStatement().use { st ->
                st.execute(
                    """
                    CREATE TABLE exams (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        acadYearSemester TEXT NOT NULL,
                        examIndex TEXT,
                        subjectName TEXT NOT NULL,
                        examDate TEXT NOT NULL,
                        startTime TEXT NOT NULL,
                        endTime TEXT NOT NULL,
                        duration TEXT NOT NULL,
                        classroom TEXT NOT NULL,
                        examMode TEXT NOT NULL,
                        examStage TEXT NOT NULL,
                        examWeekName TEXT NOT NULL,
                        examWeekId TEXT,
                        weekly INTEGER NOT NULL,
                        dayOfWeek INTEGER NOT NULL,
                        startPeriod INTEGER NOT NULL,
                        endPeriod INTEGER NOT NULL,
                        extraJson TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                st.execute(
                    """
                    INSERT INTO exams (
                        acadYearSemester, examIndex, subjectName, examDate, startTime, endTime,
                        duration, classroom, examMode, examStage, examWeekName, examWeekId,
                        weekly, dayOfWeek, startPeriod, endPeriod, extraJson
                    ) VALUES (
                        '2025-1', 'X1', '高数', '2026-01-10', '09:00', '11:00',
                        '120', 'A101', '', '', '期末', 'W1',
                        18, 6, 1, 2, '{}'
                    )
                    """.trimIndent(),
                )
                st.execute("ALTER TABLE exams ADD COLUMN source TEXT NOT NULL DEFAULT 'imported'")
                st.execute("ALTER TABLE exams ADD COLUMN locallyEdited INTEGER NOT NULL DEFAULT 0")
                st.executeQuery("SELECT subjectName, classroom, source, locallyEdited FROM exams").use { rs ->
                    assertTrue(rs.next())
                    assertEquals("高数", rs.getString("subjectName"))
                    assertEquals("A101", rs.getString("classroom"))
                    assertEquals("imported", rs.getString("source"))
                    assertEquals(0, rs.getInt("locallyEdited"))
                }
            }
        }
    }
}
