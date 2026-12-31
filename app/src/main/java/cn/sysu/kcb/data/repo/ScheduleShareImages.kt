package cn.sysu.kcb.data.repo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import cn.sysu.kcb.data.local.CourseEntity
import cn.sysu.kcb.data.local.ExamEntity
import cn.sysu.kcb.data.local.PeriodEntity
import cn.sysu.kcb.data.prefs.SettingsRepository
import cn.sysu.kcb.domain.CourseColors
import cn.sysu.kcb.domain.ExamCardText
import cn.sysu.kcb.domain.ExamTimetable
import cn.sysu.kcb.domain.PlacedCourse
import cn.sysu.kcb.domain.PlacedExam
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToInt

data class TimetableImageSpec(
    val title: String,
    val subtitle: String,
    val periods: List<PeriodEntity>,
    val placed: List<PlacedCourse>,
    val exams: List<PlacedExam>,
    val weekStart: LocalDate?,
    val themeColor: Int,
    val periodHeightDp: Int,
    val background: Int,
    val surface: Int,
    val onSurface: Int,
    val primary: Int,
    val outline: Int,
    val todayHighlight: Boolean = true,
)

data class ExamImageSpec(
    val title: String,
    val subtitle: String,
    val exams: List<ExamEntity>,
    val themeColor: Int,
    val background: Int,
    val surface: Int,
    val onSurface: Int,
    val primary: Int,
    val muted: Int,
)

object ScheduleShareImages {
    private const val WIDTH = 1080
    private const val SCALE = 3f
    private val dayNames = listOf("一", "二", "三", "四", "五", "六", "日")
    private val seatSuffix = Regex("（\\d+座）|\\(\\d+座\\)")

    fun writeTimetable(context: Context, spec: TimetableImageSpec, fileName: String): File {
        val bitmap = renderTimetable(spec)
        return writePng(context, bitmap, fileName)
    }

    fun writeExams(context: Context, spec: ExamImageSpec, fileName: String): File {
        val bitmap = renderExams(spec)
        return writePng(context, bitmap, fileName)
    }

    fun renderTimetable(spec: TimetableImageSpec): Bitmap {
        val periods = spec.periods.ifEmpty {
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
        val periodH = spec.periodHeightDp.coerceIn(
            SettingsRepository.MIN_PERIOD_HEIGHT_DP,
            SettingsRepository.MAX_PERIOD_HEIGHT_DP,
        ) * SCALE
        val headerH = 40f * SCALE
        val timeW = 40f * SCALE
        val titleH = 78f * SCALE
        val gridH = headerH + periodH * periods.size
        val height = (titleH + gridH + 16f * SCALE).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(spec.background)

        val titlePaint = textPaint(spec.onSurface, 22f * SCALE, Typeface.DEFAULT_BOLD)
        val subPaint = textPaint(withAlpha(spec.onSurface, 0.7f), 13f * SCALE, Typeface.DEFAULT)
        canvas.drawText(spec.title, 20f * SCALE, 32f * SCALE, titlePaint)
        if (spec.subtitle.isNotBlank()) {
            canvas.drawText(spec.subtitle, 20f * SCALE, 54f * SCALE, subPaint)
        }

        canvas.save()
        canvas.translate(0f, titleH)
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), gridH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.surface })

        val colW = (WIDTH - timeW) / 7f
        val today = LocalDate.now()
        val dayDates = (0..6).map { spec.weekStart?.plusDays(it.toLong()) }
        val todayCol = dayDates.indexOfFirst { it == today }
        if (spec.todayHighlight && todayCol >= 0) {
            canvas.drawRect(
                timeW + colW * todayCol,
                0f,
                timeW + colW * (todayCol + 1),
                gridH,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(spec.primary, 0.16f) },
            )
        }

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(spec.outline, 0.35f)
            strokeWidth = 1.2f
        }
        for (i in 0..periods.size) {
            val y = headerH + periodH * i
            canvas.drawLine(if (i == 0) timeW else timeW, y, WIDTH.toFloat(), y, gridPaint)
        }
        canvas.drawLine(timeW, 0f, WIDTH.toFloat(), 0f, gridPaint)
        for (d in 0..7) {
            val x = timeW + colW * d
            canvas.drawLine(x, 0f, x, gridH, gridPaint)
        }

        val months = dayDates.mapNotNull { it?.monthValue }.distinct()
        val cornerMonth = when {
            months.size >= 2 -> "${months.first()}/${months.last()}月"
            months.size == 1 -> "${months.first()}月"
            else -> "${(spec.weekStart ?: today).monthValue}月"
        }
        val periodPaint = textPaint(spec.primary, 11f * SCALE, Typeface.DEFAULT_BOLD)
        drawCentered(canvas, cornerMonth, timeW / 2f, headerH / 2f, periodPaint)

        dayNames.forEachIndexed { index, name ->
            val date = dayDates[index]
            val isToday = date == today
            val cx = timeW + colW * index + colW / 2f
            val dayPaint = textPaint(
                if (isToday) spec.primary else spec.onSurface,
                12f * SCALE,
                if (isToday) Typeface.DEFAULT_BOLD else Typeface.DEFAULT,
            )
            val datePaint = textPaint(
                if (isToday) spec.primary else withAlpha(spec.onSurface, 0.65f),
                10f * SCALE,
                if (isToday) Typeface.DEFAULT_BOLD else Typeface.DEFAULT,
            )
            val dateLabel = when {
                date == null -> ""
                spec.weekStart != null && date.monthValue != spec.weekStart.monthValue ->
                    "${date.monthValue}/${date.dayOfMonth}"
                else -> date.dayOfMonth.toString()
            }
            drawCentered(canvas, name, cx, headerH * 0.38f, dayPaint)
            drawCentered(canvas, dateLabel, cx, headerH * 0.70f, datePaint)
        }

        val timePaint = textPaint(withAlpha(spec.onSurface, 0.7f), 8f * SCALE, Typeface.DEFAULT)
        val sectionPaint = textPaint(spec.onSurface, 11f * SCALE, Typeface.DEFAULT)
        periods.forEachIndexed { index, period ->
            val top = headerH + periodH * index
            val cx = timeW / 2f
            drawCentered(canvas, "${period.sectionNumber}", cx, top + periodH * 0.32f, sectionPaint)
            if (period.startTime.isNotBlank()) {
                drawCentered(canvas, period.startTime, cx, top + periodH * 0.55f, timePaint)
            }
            if (period.endTime.isNotBlank()) {
                drawCentered(canvas, period.endTime, cx, top + periodH * 0.74f, timePaint)
            }
        }

        overlapGroups(spec.placed).forEach { group ->
            val placedCard = group.firstOrNull { !it.muted } ?: group.first()
            val course = placedCard.course
            val muted = placedCard.muted
            val cardColor = if (muted) 0xFFBDBDBD.toInt() else {
                CourseColors.display(course.color, course.courseName, spec.themeColor.toLong()).toInt()
            }
            val ink = if (muted) 0xFF424242.toInt() else 0xFFFFFFFF.toInt()
            val startPeriod = group.minOf { it.course.startPeriod }
            val endPeriod = group.maxOf { it.course.endPeriod }
            val startIndex = periods.indexOfFirst { it.sectionNumber == startPeriod }.takeIf { it >= 0 }
                ?: (startPeriod - 1)
            val span = (endPeriod - startPeriod + 1).coerceAtLeast(1)
            val left = timeW + colW * (course.dayOfWeek - 1) + SCALE
            val top = headerH + periodH * startIndex + SCALE
            val right = left + colW - 2f * SCALE
            val bottom = top + periodH * span - 2f * SCALE
            drawRoundCard(canvas, left, top, right, bottom, cardColor)
            drawCourseText(canvas, course, ink, left, top, right, bottom)
            if (group.size > 1) {
                val badge = "${group.size}"
                val badgePaint = textPaint(0xFFFFFFFF.toInt(), 8f * SCALE, Typeface.DEFAULT_BOLD)
                val bw = badgePaint.measureText(badge) + 8f * SCALE
                val bh = 12f * SCALE
                val br = right - 3f * SCALE
                val bb = bottom - 3f * SCALE
                canvas.drawRoundRect(
                    RectF(br - bw, bb - bh, br, bb),
                    3f * SCALE,
                    3f * SCALE,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x47000000 },
                )
                drawCentered(canvas, badge, br - bw / 2f, bb - bh / 2f, badgePaint)
            }
        }

        ExamTimetable.layoutLanes(spec.exams).forEach { lane ->
            val placedExam = lane.placed
            val exam = placedExam.exam
            val laneW = colW / lane.laneCount
            val left = timeW + colW * (placedExam.dayOfWeek - 1) + laneW * lane.lane + SCALE
            val top = headerH + periodH * placedExam.startOffset + SCALE
            val right = left + laneW - 2f * SCALE
            val minH = (periodH * (placedExam.endOffset - placedExam.startOffset) - 2f * SCALE)
                .coerceAtLeast(18f * SCALE)
            val bottom = top + minH
            drawRoundCard(canvas, left, top, right, bottom, ExamTimetable.CARD_COLOR.toInt())
            drawExamCardText(canvas, exam, left, top, right, bottom)
        }
        canvas.restore()
        return bitmap
    }

    fun renderExams(spec: ExamImageSpec): Bitmap {
        val pad = 16f * SCALE
        val titleH = 78f * SCALE
        val cardGap = 12f * SCALE
        val cardInner = 16f * SCALE
        val titlePaint = textPaint(spec.onSurface, 22f * SCALE, Typeface.DEFAULT_BOLD)
        val subPaint = textPaint(withAlpha(spec.onSurface, 0.7f), 13f * SCALE, Typeface.DEFAULT)
        val namePaint = textPaint(spec.onSurface, 16f * SCALE, Typeface.DEFAULT_BOLD)
        val bodyPaint = textPaint(spec.onSurface, 14f * SCALE, Typeface.DEFAULT)
        val tagPaint = textPaint(spec.muted, 12f * SCALE, Typeface.DEFAULT)
        val cardWidth = WIDTH - pad * 2
        val textWidth = (cardWidth - cardInner * 2 - 64f * SCALE).roundToInt().coerceAtLeast(1)

        data class CardMeasure(val exam: ExamEntity, val height: Float, val name: StaticLayout, val lines: List<Pair<StaticLayout, TextPaint>>)

        val cards = spec.exams.map { exam ->
            val name = layout(exam.subjectName, namePaint, textWidth)
            val time = layout("${exam.examDate}  ${exam.startTime}-${exam.endTime}".trim(), bodyPaint, textWidth)
            val place = exam.classroom.takeIf { it.isNotBlank() }?.let { layout(it, bodyPaint, textWidth) }
            val tags = listOf(exam.examWeekName, exam.examMode, exam.examStage).filter { it.isNotBlank() }
                .joinToString(" · ")
                .takeIf { it.isNotBlank() }
                ?.let { layout(it, tagPaint, textWidth) }
            val lines = buildList {
                add(time to bodyPaint)
                if (place != null) add(place to bodyPaint)
                if (tags != null) add(tags to tagPaint)
            }
            val textH = name.height + lines.sumOf { it.first.height } + 4f * SCALE * lines.size
            val height = max(textH + cardInner * 2, 72f * SCALE)
            CardMeasure(exam, height, name, lines)
        }
        val emptyH = if (cards.isEmpty()) 80f * SCALE else 0f
        val contentH = cards.sumOf { it.height.toDouble() }.toFloat() + cardGap * (cards.size - 1).coerceAtLeast(0)
        val height = (titleH + pad + contentH + emptyH + pad).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(spec.background)
        canvas.drawText(spec.title, pad, 32f * SCALE, titlePaint)
        if (spec.subtitle.isNotBlank()) {
            canvas.drawText(spec.subtitle, pad, 54f * SCALE, subPaint)
        }
        if (cards.isEmpty()) {
            val emptyPaint = textPaint(spec.muted, 14f * SCALE, Typeface.DEFAULT)
            drawCentered(canvas, "暂无考试", WIDTH / 2f, titleH + 40f * SCALE, emptyPaint)
            return bitmap
        }
        var y = titleH
        val today = LocalDate.now()
        cards.forEach { card ->
            val rect = RectF(pad, y, WIDTH - pad, y + card.height)
            canvas.drawRoundRect(rect, 12f * SCALE, 12f * SCALE, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.surface })
            var textY = y + cardInner
            canvas.save()
            canvas.translate(pad + cardInner, textY)
            card.name.draw(canvas)
            canvas.restore()
            textY += card.name.height + 4f * SCALE
            card.lines.forEach { (layout, _) ->
                canvas.save()
                canvas.translate(pad + cardInner, textY)
                layout.draw(canvas)
                canvas.restore()
                textY += layout.height + 4f * SCALE
            }
            drawCountdown(canvas, card.exam.examDate, today, WIDTH - pad - 40f * SCALE, y + card.height / 2f, spec)
            y += card.height + cardGap
        }
        return bitmap
    }

    private fun writePng(context: Context, bitmap: Bitmap, fileName: String): File {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.forEach { child ->
            if (child.isFile && child.extension.equals("png", ignoreCase = true)) {
                runCatching { child.delete() }
            }
        }
        val file = File(dir, fileName)
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return file
    }

    private fun drawCourseText(
        canvas: Canvas,
        course: CourseEntity,
        ink: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
    ) {
        val pad = 2f * SCALE
        val width = (right - left - pad * 2).roundToInt().coerceAtLeast(1)
        val namePaint = textPaint(ink, 10f * SCALE, Typeface.DEFAULT_BOLD)
        val metaPaint = textPaint(ink, 8f * SCALE, Typeface.DEFAULT)
        val lines = mutableListOf<StaticLayout>()
        lines += layout(course.courseName, namePaint, width, maxLines = 4)
        if (course.teacher.isNotBlank()) lines += layout(course.teacher, metaPaint, width, maxLines = 1)
        val place = displayPlace(course.place)
        if (place.isNotBlank()) lines += layout(place, metaPaint, width, maxLines = 3)
        var y = top + pad
        val maxY = bottom - pad
        lines.forEach { item ->
            if (y >= maxY) return
            canvas.save()
            canvas.clipRect(left + pad, y, right - pad, maxY)
            canvas.translate(left + pad, y)
            item.draw(canvas)
            canvas.restore()
            y += item.height
        }
    }

    private fun drawExamCardText(
        canvas: Canvas,
        exam: ExamEntity,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
    ) {
        val pad = 2f * SCALE
        val width = (right - left - pad * 2).roundToInt().coerceAtLeast(1)
        val metaPaint = textPaint(0xFFFFFFFF.toInt(), 8f * SCALE, Typeface.DEFAULT)
        val namePaint = textPaint(0xFFFFFFFF.toInt(), 10f * SCALE, Typeface.DEFAULT_BOLD)
        val clock = ExamTimetable.clockLabel(exam)
        val place = displayPlace(exam.classroom)
        val clockLayout = clock.takeIf { it.isNotBlank() }?.let { layout(it, metaPaint, width) }
        val placeLayout = place.takeIf { it.isNotBlank() }?.let { layout(it, metaPaint, width) }
        val reserved = (clockLayout?.height ?: 0) + (placeLayout?.height ?: 0)
        val nameLine = (12f * SCALE).roundToInt()
        val nameMax = ExamCardText.nameMaxLines(
            cardHeightPx = (bottom - top - pad * 2).roundToInt(),
            nameLinePx = nameLine,
            reservedPx = reserved,
        )
        var y = top + pad
        listOfNotNull(clockLayout, placeLayout).forEach { item ->
            canvas.save()
            canvas.translate(left + pad, y)
            item.draw(canvas)
            canvas.restore()
            y += item.height
        }
        if (nameMax > 0 && exam.subjectName.isNotBlank()) {
            val name = layout(exam.subjectName, namePaint, width, maxLines = nameMax)
            canvas.save()
            canvas.clipRect(left + pad, y, right - pad, bottom - pad)
            canvas.translate(left + pad, y)
            name.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawCountdown(
        canvas: Canvas,
        examDate: String,
        today: LocalDate,
        cx: Float,
        cy: Float,
        spec: ExamImageSpec,
    ) {
        val date = runCatching { LocalDate.parse(examDate.take(10)) }.getOrNull() ?: return
        val days = ChronoUnit.DAYS.between(today, date).toInt()
        val color = when {
            days < 0 -> spec.muted
            days <= 3 && days > 0 -> 0xFFB3261E.toInt()
            else -> spec.primary
        }
        when {
            days < 0 -> drawCentered(canvas, "已结束", cx, cy, textPaint(color, 12f * SCALE, Typeface.DEFAULT))
            days == 0 -> drawCentered(canvas, "今天", cx, cy, textPaint(color, 16f * SCALE, Typeface.DEFAULT_BOLD))
            days == 1 -> drawCentered(canvas, "明天", cx, cy, textPaint(color, 16f * SCALE, Typeface.DEFAULT_BOLD))
            else -> {
                drawCentered(canvas, "$days", cx, cy - 8f * SCALE, textPaint(color, 22f * SCALE, Typeface.DEFAULT_BOLD))
                drawCentered(canvas, "天后", cx, cy + 12f * SCALE, textPaint(withAlpha(color, 0.8f), 11f * SCALE, Typeface.DEFAULT))
            }
        }
    }

    private fun overlapGroups(courses: List<PlacedCourse>): List<List<PlacedCourse>> {
        val result = mutableListOf<List<PlacedCourse>>()
        for ((_, dayCourses) in courses.groupBy { it.course.dayOfWeek }) {
            val remaining = dayCourses
                .sortedWith(compareBy({ it.course.startPeriod }, { it.course.endPeriod }, { it.course.courseName }, { it.course.id }))
                .toMutableList()
            while (remaining.isNotEmpty()) {
                val group = mutableListOf(remaining.removeAt(0))
                var changed = true
                while (changed) {
                    changed = false
                    val start = group.minOf { it.course.startPeriod }
                    val end = group.maxOf { it.course.endPeriod }
                    val hit = remaining.filter { it.course.startPeriod <= end && it.course.endPeriod >= start }
                    if (hit.isNotEmpty()) {
                        remaining.removeAll(hit.toSet())
                        group += hit
                        changed = true
                    }
                }
                result += group.sortedBy { if (it.muted) 1 else 0 }
            }
        }
        return result
    }

    private fun displayPlace(place: String): String =
        place.replace(seatSuffix, "").replace("/", "\n").trim()

    private fun drawRoundCard(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, color: Int) {
        canvas.drawRoundRect(
            RectF(left, top, right, bottom),
            5f * SCALE,
            5f * SCALE,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color },
        )
    }

    private fun textPaint(color: Int, size: Float, typeface: Typeface): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            this.typeface = typeface
        }

    private fun drawCentered(canvas: Canvas, text: String, cx: Float, cy: Float, paint: TextPaint) {
        if (text.isBlank()) return
        val x = cx - paint.measureText(text) / 2f
        val y = cy - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(text, x, y, paint)
    }

    private fun layout(text: String, paint: TextPaint, width: Int, maxLines: Int = Int.MAX_VALUE): StaticLayout {
        val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
        if (maxLines != Int.MAX_VALUE) {
            builder.setMaxLines(maxLines).setEllipsize(TextUtils.TruncateAt.END)
        }
        return builder.build()
    }

    private fun withAlpha(color: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255).roundToInt()
        return (color and 0x00FFFFFF) or (a shl 24)
    }
}
