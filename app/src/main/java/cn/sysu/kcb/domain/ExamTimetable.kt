package cn.sysu.kcb.domain

import cn.sysu.kcb.data.local.ExamEntity
import cn.sysu.kcb.data.local.PeriodEntity
import cn.sysu.kcb.data.local.WeekEntity
import java.time.Duration
import java.time.LocalTime

data class PlacedExam(
    val exam: ExamEntity,
    val dayOfWeek: Int,
    val startPeriod: Int,
    val endPeriod: Int,
)

object ExamTimetable {
    const val CARD_COLOR = 0xFFB71C1C

    fun placedExams(
        exams: List<ExamEntity>,
        weekNo: Int,
        weeks: List<WeekEntity>,
        periods: List<PeriodEntity>,
        semesterStartMillis: Long,
    ): List<PlacedExam> = exams.mapNotNull { exam ->
        placeExam(exam, weekNo, weeks, periods, semesterStartMillis)
    }

    fun placeExam(
        exam: ExamEntity,
        weekNo: Int,
        weeks: List<WeekEntity>,
        periods: List<PeriodEntity>,
        semesterStartMillis: Long,
    ): PlacedExam? {
        val date = TeachingWeek.parseLocalDate(exam.examDate)
        val weekly = when {
            date != null -> TeachingWeek.resolveWeek(date, weeks, semesterStartMillis)
            exam.weekly > 0 -> exam.weekly
            else -> null
        } ?: return null
        if (weekly != weekNo) return null
        val day = date?.dayOfWeek?.value
            ?: exam.dayOfWeek.takeIf { it in 1..7 }
            ?: return null
        val span = periodSpan(exam, periods) ?: return null
        return PlacedExam(
            exam = exam,
            dayOfWeek = day,
            startPeriod = span.first,
            endPeriod = span.second,
        )
    }

    fun periodSpan(exam: ExamEntity, periods: List<PeriodEntity>): Pair<Int, Int>? {
        val start = parseClock(exam.startTime)
        val end = parseClock(exam.endTime)
        val timed = periods.mapNotNull { period ->
            val periodStart = parseClock(period.startTime) ?: return@mapNotNull null
            val periodEnd = parseClock(period.endTime) ?: periodStart
            TimedPeriod(period.sectionNumber, periodStart, periodEnd)
        }
        if (start != null && timed.isNotEmpty()) {
            val examEnd = when {
                end != null && end.isAfter(start) -> end
                end != null && end == start -> start.plusMinutes(1)
                else -> start.plusMinutes(1)
            }
            val overlapping = timed.filter { start.isBefore(it.end) && examEnd.isAfter(it.start) }
            if (overlapping.isNotEmpty()) {
                return overlapping.minOf { it.section } to overlapping.maxOf { it.section }
            }
            val nearest = timed.minBy { distanceMinutes(start, it) }
            return nearest.section to nearest.section
        }
        if (exam.startPeriod > 0) {
            val endPeriod = exam.endPeriod.takeIf { it >= exam.startPeriod } ?: exam.startPeriod
            return exam.startPeriod to endPeriod
        }
        return null
    }

    fun parseClock(raw: String): LocalTime? {
        val text = raw.trim().replace('：', ':')
        if (text.isBlank()) return null
        val match = CLOCK.find(text) ?: return null
        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        if (hour !in 0..23 || minute !in 0..59) return null
        return LocalTime.of(hour, minute)
    }

    private fun distanceMinutes(time: LocalTime, period: TimedPeriod): Long {
        if (!time.isBefore(period.start) && time.isBefore(period.end)) return 0
        val toStart = Duration.between(time, period.start).abs().toMinutes()
        val toEnd = Duration.between(time, period.end).abs().toMinutes()
        return minOf(toStart, toEnd)
    }

    private data class TimedPeriod(
        val section: Int,
        val start: LocalTime,
        val end: LocalTime,
    )

    private val CLOCK = Regex("""(\d{1,2}):(\d{2})""")
}
