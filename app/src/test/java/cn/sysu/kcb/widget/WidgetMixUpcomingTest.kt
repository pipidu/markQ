package cn.sysu.kcb.widget

import cn.sysu.kcb.data.local.ExamEntity
import com.markq.data.local.EntryEntity
import com.markq.data.local.EntryWithAttachments
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetMixUpcomingTest {
    @Test
    fun mixesFutureExamAndTargetMarkAheadOfLaterClass() {
        val now = 1_767_000_000_000L
        val mixed = WidgetData.mixUpcoming(
            courses = listOf(
                UpcomingItem("高数", "明天 08:00", "A1", 0xFF000000, false, "课程", now + 86_400_000L),
            ),
            exams = listOf(
                ExamEntity(
                    acadYearSemester = "2025-1",
                    subjectName = "英语",
                    examDate = "2025-12-30",
                    startTime = "07:00",
                    endTime = "11:00",
                    classroom = "B2",
                ),
            ),
            marks = listOf(
                EntryWithAttachments(
                    entry = EntryEntity(
                        id = "m1",
                        occurredAt = now,
                        createdAt = now,
                        contentUpdatedAt = now,
                        statusUpdatedAt = now,
                        text = "交作业",
                        createdBy = "ada",
                        updatedBy = "ada",
                        completed = false,
                        completedBy = null,
                        completedAt = null,
                        deleted = false,
                        deletedBy = null,
                        deletedAt = null,
                        color = "#5B8DEF",
                        dirty = false,
                        remoteEtag = null,
                        targetAt = now + 3_600_000L,
                        showTargetOnTimetable = true,
                    ),
                    attachments = emptyList(),
                ),
            ),
            pins = emptyList(),
            limit = 2,
            theme = 0xFF0B6E4F,
            nowMillis = now,
        )
        assertEquals(listOf("标记", "考试"), mixed.map { it.kind })
        assertEquals("交作业", mixed[0].name)
        assertEquals("英语", mixed[1].name)
    }
}
