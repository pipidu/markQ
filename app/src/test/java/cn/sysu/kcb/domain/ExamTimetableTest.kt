package cn.sysu.kcb.domain

import cn.sysu.kcb.data.local.ExamEntity
import cn.sysu.kcb.data.local.PeriodEntity
import cn.sysu.kcb.data.local.WeekEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ExamTimetableTest {
    private val weeks = listOf(
        WeekEntity(
            acadYearSemester = "2026-1",
            weekly = 18,
            weeklyName = "第18周",
            startDate = "2027-01-04",
            endDate = "2027-01-10",
        ),
    )
    private val periods = DefaultPeriods.list.map { period ->
        PeriodEntity(
            acadYearSemester = "2026-1",
            sectionNumber = period.section,
            minorName = period.name,
            startTime = period.start,
            endTime = period.end,
            bigSection = period.big,
            bigSectionName = period.bigName,
        )
    }

    @Test
    fun examCardFollowsClockTimeAcrossPeriodCells() {
        val exam = exam(
            name = "离散数学",
            date = "2027-01-04",
            start = "09:30",
            end = "11:30",
        )
        val placed = ExamTimetable.placeExam(exam, 18, weeks, periods, 0L)!!
        val start = ExamTimetable.rowOffset(LocalTime.of(9, 30), periods)!!
        val end = ExamTimetable.rowOffset(LocalTime.of(11, 30), periods)!!
        assertEquals(1, placed.dayOfWeek)
        assertEquals(start, placed.startOffset, 0.001f)
        assertEquals(end, placed.endOffset, 0.001f)
        assertTrue(placed.startOffset > 1f && placed.startOffset < 2f)
        assertTrue(placed.endOffset > 3f && placed.endOffset < 4f)
        assertTrue(placed.endOffset - placed.startOffset > 1.5f)
    }

    @Test
    fun afternoonExamUsesClockOffsetsInsteadOfWholePeriods() {
        val exam = exam(
            name = "微电子学导论",
            date = "2027-01-04",
            start = "14:30",
            end = "16:30",
        )
        val placed = ExamTimetable.placeExam(exam, 18, weeks, periods, 0L)!!
        assertEquals(ExamTimetable.rowOffset(LocalTime.of(14, 30), periods)!!, placed.startOffset, 0.001f)
        assertEquals(ExamTimetable.rowOffset(LocalTime.of(16, 30), periods)!!, placed.endOffset, 0.001f)
        assertTrue(placed.startOffset > 4f && placed.startOffset < 5f)
        assertEquals(6f, placed.endOffset, 0.001f)
    }

    @Test
    fun examOnAnotherWeekIsHidden() {
        val exam = exam(
            name = "信号与系统",
            date = "2027-01-06",
            start = "14:30",
            end = "16:30",
        )
        assertNull(ExamTimetable.placeExam(exam, 17, weeks, periods, 0L))
        assertEquals(3, ExamTimetable.placeExam(exam, 18, weeks, periods, 0L)?.dayOfWeek)
    }

    @Test
    fun storedPeriodsAreUsedWhenClockTimesAreMissing() {
        val exam = exam(
            name = "高数",
            date = "2027-01-07",
            start = "",
            end = "",
            startPeriod = 5,
            endPeriod = 6,
        )
        val placed = ExamTimetable.placeExam(exam, 18, weeks, periods, 0L)!!
        assertEquals(4, placed.dayOfWeek)
        assertEquals(5, placed.startPeriod)
        assertEquals(6, placed.endPeriod)
        assertEquals(4f, placed.startOffset, 0.001f)
        assertEquals(6f, placed.endOffset, 0.001f)
    }

    @Test
    fun overlappingExamsShareSideBySideLanes() {
        val first = exam(name = "离散数学", date = "2027-01-04", start = "09:30", end = "11:30")
        val second = exam(name = "线性代数", date = "2027-01-04", start = "10:30", end = "12:00")
        val placed = ExamTimetable.placedExams(listOf(first, second), 18, weeks, periods, 0L)
        val lanes = ExamTimetable.layoutLanes(placed)
        assertEquals(2, lanes.size)
        assertEquals(2, lanes.maxOf { it.laneCount })
        assertEquals(setOf(0, 1), lanes.map { it.lane }.toSet())
    }

    @Test
    fun clockLabelKeepsTheFullStartAndEnd() {
        val exam = exam(
            name = "离散数学",
            date = "2027-01-04",
            start = "09:30",
            end = "11:30",
        )
        assertEquals("09:30-11:30", ExamTimetable.clockLabel(exam))
        val ranged = exam(
            name = "英语",
            date = "2027-01-04",
            start = "09:30-11:30",
            end = "",
        )
        assertEquals("09:30-11:30", ExamTimetable.clockLabel(ranged))
    }

    @Test
    fun rangeInsideStartTimeStillSpansTheRealDuration() {
        val exam = exam(
            name = "英语",
            date = "2027-01-04",
            start = "09:30-11:30",
            end = "",
        )
        val placed = ExamTimetable.placeExam(exam, 18, weeks, periods, 0L)!!
        assertEquals(ExamTimetable.rowOffset(LocalTime.of(9, 30), periods)!!, placed.startOffset, 0.001f)
        assertEquals(ExamTimetable.rowOffset(LocalTime.of(11, 30), periods)!!, placed.endOffset, 0.001f)
    }

    private fun exam(
        name: String,
        date: String,
        start: String,
        end: String,
        startPeriod: Int = 0,
        endPeriod: Int = 0,
    ) = ExamEntity(
        acadYearSemester = "2026-1",
        subjectName = name,
        examDate = date,
        startTime = start,
        endTime = end,
        startPeriod = startPeriod,
        endPeriod = endPeriod,
    )
}
