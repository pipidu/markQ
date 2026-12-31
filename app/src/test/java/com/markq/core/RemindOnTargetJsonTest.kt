package com.markq.core

import com.markq.data.remote.RemoteEntry
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RemindOnTargetJsonTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun missingRemindFieldDefaultsToFalse() {
        val raw = """
            {
              "id":"e1",
              "occurredAt":"2026-01-01T00:00:00Z",
              "createdAt":"2026-01-01T00:00:00Z",
              "contentUpdatedAt":"2026-01-01T00:00:00Z",
              "statusUpdatedAt":"2026-01-01T00:00:00Z",
              "text":"old",
              "createdBy":"ada",
              "updatedBy":"ada"
            }
        """.trimIndent()
        val entry = json.decodeFromString(RemoteEntry.serializer(), raw).toModel()
        assertFalse(entry.remindOnTarget)
    }

    @Test
    fun mergeKeepsNewerReminderFlag() {
        val older = sample(remind = false, contentAt = Instant.parse("2026-01-01T00:00:00Z"))
        val newer = sample(remind = true, contentAt = Instant.parse("2026-01-02T00:00:00Z"))
        val merged = EntryMerge.merge(older, newer)
        assertTrue(merged.remindOnTarget)
        assertEquals(newer.contentUpdatedAt, merged.contentUpdatedAt)
    }

    private fun sample(remind: Boolean, contentAt: Instant) = MarkEntry(
        id = "e1",
        occurredAt = Instant.parse("2026-01-01T00:00:00Z"),
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        contentUpdatedAt = contentAt,
        statusUpdatedAt = Instant.parse("2026-01-01T00:00:00Z"),
        text = "t",
        createdBy = "ada",
        updatedBy = "ada",
        remindOnTarget = remind,
        targetAt = Instant.parse("2026-01-03T00:00:00Z"),
    )
}
