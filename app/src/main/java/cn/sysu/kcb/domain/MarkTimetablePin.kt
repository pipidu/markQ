package cn.sysu.kcb.domain

import cn.sysu.kcb.data.local.PeriodEntity
import cn.sysu.kcb.data.local.WeekEntity
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class MarkPinKind { Occurred, Target }

data class MarkTimetablePin(
    val entryId: String,
    val kind: MarkPinKind,
    val week: Int,
    val dayOfWeek: Int,
    val periodIndex: Int,
    val yFrac: Float,
    val title: String,
    val body: String,
    val color: Long,
    val independent: Boolean,
)

data class MarkTimetableSource(
    val id: String,
    val text: String,
    val color: String?,
    val occurredAt: Long,
    val targetAt: Long?,
    val showOccurredOnTimetable: Boolean,
    val showTargetOnTimetable: Boolean,
    val independent: Boolean,
    val deleted: Boolean = false,
)

object MarkTimetablePins {
    private val clock = DateTimeFormatter.ofPattern("HH:mm")

    fun pinsForWeek(
        marks: List<MarkTimetableSource>,
        weekNo: Int,
        weeks: List<WeekEntity>,
        periods: List<PeriodEntity>,
        semesterStartMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<MarkTimetablePin> {
        if (weekNo <= 0) return emptyList()
        val rows = periods.ifEmpty { defaultPeriods() }
        val out = ArrayList<MarkTimetablePin>()
        for (mark in marks) {
            if (mark.deleted) continue
            if (mark.showOccurredOnTimetable) {
                pin(mark, MarkPinKind.Occurred, mark.occurredAt, weekNo, weeks, rows, semesterStartMillis, zone)
                    ?.let(out::add)
            }
            val target = mark.targetAt
            if (mark.showTargetOnTimetable && target != null && target > 0L) {
                pin(mark, MarkPinKind.Target, target, weekNo, weeks, rows, semesterStartMillis, zone)
                    ?.let(out::add)
            }
        }
        return out
    }

    private fun pin(
        mark: MarkTimetableSource,
        kind: MarkPinKind,
        epochMs: Long,
        weekNo: Int,
        weeks: List<WeekEntity>,
        periods: List<PeriodEntity>,
        semesterStartMillis: Long,
        zone: ZoneId,
    ): MarkTimetablePin? {
        val zoned = Instant.ofEpochMilli(epochMs).atZone(zone)
        val week = TeachingWeek.resolveWeek(zoned.toLocalDate(), weeks, semesterStartMillis) ?: return null
        if (week != weekNo) return null
        val time = zoned.toLocalTime()
        val (index, frac) = locate(time, periods)
        val stamp = clock.format(time)
        val kindLabel = if (kind == MarkPinKind.Occurred) "标记" else "目标"
        val body = mark.text.trim().ifBlank { "（无文字）" }
        return MarkTimetablePin(
            entryId = mark.id,
            kind = kind,
            week = week,
            dayOfWeek = zoned.dayOfWeek.value,
            periodIndex = index,
            yFrac = frac,
            title = "$kindLabel $stamp",
            body = body,
            color = paperColor(mark.color, kind),
            independent = mark.independent,
        )
    }

    internal fun locate(time: LocalTime, periods: List<PeriodEntity>): Pair<Int, Float> {
        if (periods.isEmpty()) return 0 to 0.1f
        val parsed = periods.map { parseClock(it.startTime) to parseClock(it.endTime) }
        parsed.forEachIndexed { index, (start, end) ->
            if (start != null && end != null && !time.isBefore(start) && time.isBefore(end)) {
                val span = java.time.Duration.between(start, end).toMinutes().coerceAtLeast(1)
                val into = java.time.Duration.between(start, time).toMinutes().coerceAtLeast(0)
                return index to (into.toFloat() / span.toFloat()).coerceIn(0.05f, 0.85f)
            }
        }
        val firstStart = parsed.firstOrNull()?.first
        if (firstStart != null && time.isBefore(firstStart)) return 0 to 0.08f
        val lastEnd = parsed.lastOrNull()?.second
        if (lastEnd != null && !time.isBefore(lastEnd)) return periods.lastIndex to 0.72f
        var best = 0
        var bestDelta = Long.MAX_VALUE
        parsed.forEachIndexed { index, (start, _) ->
            if (start == null) return@forEachIndexed
            val delta = kotlin.math.abs(java.time.Duration.between(start, time).toMinutes())
            if (delta < bestDelta) {
                bestDelta = delta
                best = index
            }
        }
        return best to 0.2f
    }

    internal fun parseClock(raw: String?): LocalTime? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        return parseClockTime(text)
    }

    private fun paperColor(hex: String?, kind: MarkPinKind): Long {
        val parsed = com.markq.core.MarkColor.parseArgb(hex)
        if (parsed != null) return parsed
        return if (kind == MarkPinKind.Target) 0xFFFFCCBCL else 0xFFFFF59DL
    }

    private fun defaultPeriods(): List<PeriodEntity> =
        (1..11).map {
            PeriodEntity(
                sectionNumber = it,
                acadYearSemester = "",
                minorName = "第${it}节",
                startTime = "",
                endTime = "",
                bigSection = "",
                bigSectionName = "",
            )
        }
}
