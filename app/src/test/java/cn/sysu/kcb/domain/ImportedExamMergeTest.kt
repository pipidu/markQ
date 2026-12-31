package cn.sysu.kcb.domain

import cn.sysu.kcb.data.local.ExamEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportedExamMergeTest {
    @Test
    fun keepsManualAndEditedExamsBySkippingMatchingIncomingRows() {
        val retained = listOf(
            exam(id = 1, index = "A1", name = "高数", date = "2026-01-10", start = "09:00", source = "manual"),
            exam(id = 2, index = "B2", name = "英语", date = "2026-01-11", start = "14:00", edited = true),
        )
        val incoming = listOf(
            exam(index = "A1", name = "高数-新", date = "2026-01-10", start = "09:00"),
            exam(index = "B2", name = "英语", date = "2026-01-12", start = "08:00"),
            exam(index = "C3", name = "物理", date = "2026-01-13", start = "09:00"),
        )
        val inserted = incomingImportedExamsToInsert(incoming, retained)
        assertEquals(listOf("物理"), inserted.map { it.subjectName })
        assertTrue(inserted.all { it.source == "imported" && !it.locallyEdited })
    }

    @Test
    fun matchesBySubjectDateAndStartWhenIndexMissing() {
        val retained = listOf(
            exam(id = 3, name = "线代", date = "2026-01-15", start = "09:30", source = "manual"),
        )
        val incoming = listOf(
            exam(name = "线代", date = "2026-01-15", start = "09:30"),
            exam(name = "线代", date = "2026-01-16", start = "09:30"),
        )
        val inserted = incomingImportedExamsToInsert(incoming, retained)
        assertEquals(listOf("2026-01-16"), inserted.map { it.examDate })
    }

    private fun exam(
        id: Long = 0,
        index: String? = null,
        name: String,
        date: String,
        start: String,
        source: String = "imported",
        edited: Boolean = false,
    ) = ExamEntity(
        id = id,
        acadYearSemester = "2025-1",
        examIndex = index,
        subjectName = name,
        examDate = date,
        startTime = start,
        endTime = "11:00",
        source = source,
        locallyEdited = edited,
    )
}
