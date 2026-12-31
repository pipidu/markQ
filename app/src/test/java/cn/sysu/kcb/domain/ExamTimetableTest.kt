package cn.sysu.kcb.domain

import cn.sysu.kcb.data.local.ExamEntity
import cn.sysu.kcb.data.local.PeriodEntity
import cn.sysu.kcb.data.local.WeekEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
    fun examDateAndClockTimesLandOnTheMatchingWeekdayAndPeriods() {
        val exam = exam(
            name = "离散数学",
            date = "2027-01-04",
            start = "09:30",
            end = "11:30",
        )
        val placed = ExamTimetable.placeExam(exam, 18, weeks, periods, 0L)
        assertEquals(1, placed?.dayOfWeek)
        assertEquals(2, placed?.startPeriod)
        assertEquals(4, placed?.endPeriod)
    }

    @Test
    fun afternoonExamUsesTheOverlappingClassPeriods() {
        val exam = exam(
            name = "微电子学导论",
            date = "2027-01-04",
            start = "14:30",
            end = "16:30",
        )
        val placed = ExamTimetable.placeExam(exam, 18, weeks, periods, 0L)
        assertEquals(5, placed?.startPeriod)
        assertEquals(6, placed?.endPeriod)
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
        val placed = ExamTimetable.placeExam(exam, 18, weeks, periods, 0L)
        assertEquals(4, placed?.dayOfWeek)
        assertEquals(5, placed?.startPeriod)
        assertEquals(6, placed?.endPeriod)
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
