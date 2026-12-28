package cn.sysu.kcb.domain

import cn.sysu.kcb.data.local.PeriodEntity
import cn.sysu.kcb.data.local.WeekEntity
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkTimetablePinTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val weeks = listOf(
        WeekEntity(acadYearSemester = "2026-2027-1", weekly = 1, weeklyName = "第1周", startDate = "2026-09-07", endDate = "2026-09-13"),
        WeekEntity(acadYearSemester = "2026-2027-1", weekly = 2, weeklyName = "第2周", startDate = "2026-09-14", endDate = "2026-09-20"),
    )
    private val periods = listOf(
        PeriodEntity(acadYearSemester = "2026-2027-1", sectionNumber = 1, minorName = "第1节", startTime = "08:00", endTime = "08:45", bigSection = "1", bigSectionName = "第一大节"),
        PeriodEntity(acadYearSemester = "2026-2027-1", sectionNumber = 2, minorName = "第2节", startTime = "08:55", endTime = "09:40", bigSection = "1", bigSectionName = "第一大节"),
    )

    @Test
    fun uncheckedMarksStayOffTimetable() {
        val pins = MarkTimetablePins.pinsForWeek(
            marks = listOf(source(showOccurred = false, showTarget = false, targetAt = epoch("2026-09-08T10:00:00"))),
            weekNo = 1,
            weeks = weeks,
            periods = periods,
            semesterStartMillis = 0L,
            zone = zone,
        )
        assertTrue(pins.isEmpty())
    }

    @Test
    fun occurredAndTargetPinsLandOnTheirWeekAndDay() {
        val pins = MarkTimetablePins.pinsForWeek(
            marks = listOf(
                source(
                    showOccurred = true,
                    showTarget = true,
                    occurredAt = epoch("2026-09-08T08:10:00"),
                    targetAt = epoch("2026-09-15T09:00:00"),
                ),
            ),
            weekNo = 1,
            weeks = weeks,
            periods = periods,
            semesterStartMillis = 0L,
            zone = zone,
        )
        assertEquals(1, pins.size)
        assertEquals(MarkPinKind.Occurred, pins[0].kind)
        assertEquals(2, pins[0].dayOfWeek)
        assertEquals(0, pins[0].periodIndex)

        val week2 = MarkTimetablePins.pinsForWeek(
            marks = listOf(
                source(
                    showOccurred = true,
                    showTarget = true,
                    occurredAt = epoch("2026-09-08T08:10:00"),
                    targetAt = epoch("2026-09-15T09:00:00"),
                ),
            ),
            weekNo = 2,
            weeks = weeks,
            periods = periods,
            semesterStartMillis = 0L,
            zone = zone,
        )
        assertEquals(1, week2.size)
        assertEquals(MarkPinKind.Target, week2[0].kind)
        assertEquals(2, week2[0].dayOfWeek)
        assertEquals(1, week2[0].periodIndex)
    }

    private fun source(
        showOccurred: Boolean,
        showTarget: Boolean,
        occurredAt: Long = epoch("2026-09-08T08:10:00"),
        targetAt: Long? = null,
    ) = MarkTimetableSource(
        id = "m1",
        text = "交作业",
        color = null,
        occurredAt = occurredAt,
        targetAt = targetAt,
        showOccurredOnTimetable = showOccurred,
        showTargetOnTimetable = showTarget,
        independent = false,
    )

    private fun epoch(local: String): Long =
        LocalDateTime.parse(local).atZone(zone).toInstant().toEpochMilli()
}
