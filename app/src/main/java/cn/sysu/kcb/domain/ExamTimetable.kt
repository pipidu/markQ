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
    val startOffset: Float,
    val endOffset: Float,
)

data class ExamLane(
    val placed: PlacedExam,
    val lane: Int,
    val laneCount: Int,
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
        val rows = periods.ifEmpty { defaultRows() }
        val clock = clockRange(exam)
        if (clock != null) {
            val startOffset = rowOffset(clock.first, rows)
            val endOffset = rowOffset(clock.second, rows)
            if (startOffset != null && endOffset != null) {
                val end = if (endOffset > startOffset) endOffset else startOffset + 0.6f
                return PlacedExam(
                    exam = exam,
                    dayOfWeek = day,
                    startPeriod = periodAt(startOffset, rows),
                    endPeriod = periodAt((end - 0.001f).coerceAtLeast(startOffset), rows),
                    startOffset = startOffset,
                    endOffset = end,
                )
            }
        }
        val span = periodSpan(exam, rows) ?: return null
        val startIndex = rows.indexOfFirst { it.sectionNumber == span.first }.takeIf { it >= 0 }
            ?: (span.first - 1).coerceAtLeast(0)
        val endIndex = rows.indexOfFirst { it.sectionNumber == span.second }.takeIf { it >= 0 }
            ?: (span.second - 1).coerceAtLeast(startIndex)
        return PlacedExam(
            exam = exam,
            dayOfWeek = day,
            startPeriod = span.first,
            endPeriod = span.second,
            startOffset = startIndex.toFloat(),
            endOffset = (endIndex + 1).toFloat(),
        )
    }

    fun layoutLanes(exams: List<PlacedExam>): List<ExamLane> {
        val out = mutableListOf<ExamLane>()
        for ((_, dayExams) in exams.groupBy { it.dayOfWeek }) {
            val remaining = dayExams.sortedWith(
                compareBy({ it.startOffset }, { it.endOffset }, { it.exam.subjectName }, { it.exam.id }),
            ).toMutableList()
            val clusters = mutableListOf<List<PlacedExam>>()
            while (remaining.isNotEmpty()) {
                val cluster = mutableListOf(remaining.removeAt(0))
                var changed = true
                while (changed) {
                    changed = false
                    val start = cluster.minOf { it.startOffset }
                    val end = cluster.maxOf { it.endOffset }
                    val hit = remaining.filter { it.startOffset < end && it.endOffset > start }
                    if (hit.isNotEmpty()) {
                        remaining.removeAll(hit.toSet())
                        cluster += hit
                        changed = true
                    }
                }
                clusters += cluster
            }
            for (cluster in clusters) {
                val laneEnds = mutableListOf<Float>()
                val assigned = cluster.map { exam ->
                    val lane = laneEnds.indexOfFirst { it <= exam.startOffset }.takeIf { it >= 0 }
                        ?: laneEnds.size.also { laneEnds += exam.endOffset }
                    if (lane < laneEnds.size) laneEnds[lane] = exam.endOffset
                    exam to lane
                }
                val laneCount = laneEnds.size.coerceAtLeast(1)
                assigned.forEach { (exam, lane) ->
                    out += ExamLane(exam, lane, laneCount)
                }
            }
        }
        return out
    }

    fun rowOffset(time: LocalTime, periods: List<PeriodEntity>): Float? {
        val timed = periods.mapIndexedNotNull { index, period ->
            val start = parseClock(period.startTime) ?: return@mapIndexedNotNull null
            val end = parseClock(period.endTime)?.takeIf { !it.isBefore(start) } ?: start
            TimedPeriod(index, start, end)
        }
        if (timed.isEmpty()) return null
        val first = timed.first()
        val last = timed.last()
        if (!time.isAfter(first.start)) return first.index.toFloat()
        if (!time.isBefore(last.end)) return (last.index + 1).toFloat()
        for (period in timed) {
            if (time.isBefore(period.start)) return period.index.toFloat()
            if (!time.isAfter(period.end)) {
                val span = Duration.between(period.start, period.end).toMinutes().coerceAtLeast(1)
                val into = Duration.between(period.start, time).toMinutes().coerceIn(0, span)
                return period.index + into.toFloat() / span.toFloat()
            }
        }
        return (last.index + 1).toFloat()
    }

    fun periodSpan(exam: ExamEntity, periods: List<PeriodEntity>): Pair<Int, Int>? {
        val clock = clockRange(exam)
        val timed = periods.mapNotNull { period ->
            val periodStart = parseClock(period.startTime) ?: return@mapNotNull null
            val periodEnd = parseClock(period.endTime) ?: periodStart
            TimedClock(period.sectionNumber, periodStart, periodEnd)
        }
        if (clock != null && timed.isNotEmpty()) {
            val overlapping = timed.filter { clock.first.isBefore(it.end) && clock.second.isAfter(it.start) }
            if (overlapping.isNotEmpty()) {
                return overlapping.minOf { it.section } to overlapping.maxOf { it.section }
            }
            val nearest = timed.minBy { distanceMinutes(clock.first, it) }
            return nearest.section to nearest.section
        }
        if (exam.startPeriod > 0) {
            val endPeriod = exam.endPeriod.takeIf { it >= exam.startPeriod } ?: exam.startPeriod
            return exam.startPeriod to endPeriod
        }
        return null
    }

    fun clockLabel(exam: ExamEntity): String {
        val start = parseClock(exam.startTime)
        val end = parseClock(exam.endTime)
        if (start != null && end != null && !end.isBefore(start)) {
            return "${formatClock(start)}-${formatClock(end)}"
        }
        val fromStart = clocksIn(exam.startTime)
        if (fromStart.size >= 2 && fromStart[1].isAfter(fromStart[0])) {
            return "${formatClock(fromStart[0])}-${formatClock(fromStart[1])}"
        }
        val fromEnd = clocksIn(exam.endTime)
        if (fromEnd.size >= 2 && fromEnd[1].isAfter(fromEnd[0])) {
            return "${formatClock(fromEnd[0])}-${formatClock(fromEnd[1])}"
        }
        return listOf(exam.startTime, exam.endTime).filter { it.isNotBlank() }.joinToString("-")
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

    private fun clockRange(exam: ExamEntity): Pair<LocalTime, LocalTime>? {
        val start = parseClock(exam.startTime)
        val end = parseClock(exam.endTime)
        if (start != null && end != null && end.isAfter(start)) return start to end
        val fromStart = clocksIn(exam.startTime)
        if (fromStart.size >= 2 && fromStart[1].isAfter(fromStart[0])) return fromStart[0] to fromStart[1]
        val fromEnd = clocksIn(exam.endTime)
        if (start != null && fromEnd.size >= 2 && fromEnd[1].isAfter(fromEnd[0])) return fromEnd[0] to fromEnd[1]
        if (start != null && end != null && end == start) return start to start.plusMinutes(1)
        if (start != null) return start to start.plusMinutes(1)
        return null
    }

    private fun formatClock(time: LocalTime): String =
        "%02d:%02d".format(time.hour, time.minute)

    private fun clocksIn(raw: String): List<LocalTime> =
        CLOCK.findAll(raw.replace('：', ':')).mapNotNull { match ->
            val hour = match.groupValues[1].toInt()
            val minute = match.groupValues[2].toInt()
            if (hour in 0..23 && minute in 0..59) LocalTime.of(hour, minute) else null
        }.toList()

    private fun periodAt(offset: Float, periods: List<PeriodEntity>): Int {
        if (periods.isEmpty()) return 1
        val index = offset.toInt().coerceIn(0, periods.lastIndex)
        return periods[index].sectionNumber
    }

    private fun distanceMinutes(time: LocalTime, period: TimedClock): Long {
        if (!time.isBefore(period.start) && time.isBefore(period.end)) return 0
        val toStart = Duration.between(time, period.start).abs().toMinutes()
        val toEnd = Duration.between(time, period.end).abs().toMinutes()
        return minOf(toStart, toEnd)
    }

    private fun defaultRows(): List<PeriodEntity> = DefaultPeriods.list.map { period ->
        PeriodEntity(
            acadYearSemester = "",
            sectionNumber = period.section,
            minorName = period.name,
            startTime = period.start,
            endTime = period.end,
            bigSection = period.big,
            bigSectionName = period.bigName,
        )
    }

    private data class TimedPeriod(
        val index: Int,
        val start: LocalTime,
        val end: LocalTime,
    )

    private data class TimedClock(
        val section: Int,
        val start: LocalTime,
        val end: LocalTime,
    )

    private val CLOCK = Regex("""(\d{1,2}):(\d{2})""")
}
