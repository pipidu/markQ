package cn.sysu.kcb.ui.share

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import cn.sysu.kcb.KcbApp
import cn.sysu.kcb.data.local.ExamEntity
import cn.sysu.kcb.data.local.PeriodEntity
import cn.sysu.kcb.data.repo.ExamImageSpec
import cn.sysu.kcb.data.repo.ScheduleShareImages
import cn.sysu.kcb.data.repo.TimetableImageSpec
import cn.sysu.kcb.domain.PlacedCourse
import cn.sysu.kcb.domain.PlacedExam
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

suspend fun shareTimetableImage(
    context: Context,
    title: String,
    subtitle: String,
    periods: List<PeriodEntity>,
    placed: List<PlacedCourse>,
    exams: List<PlacedExam>,
    weekStart: LocalDate?,
    themeColor: Long,
    periodHeightDp: Int,
    scheme: ColorScheme,
) {
    val file = withContext(Dispatchers.Default) {
        ScheduleShareImages.writeTimetable(
            context,
            TimetableImageSpec(
                title = title,
                subtitle = subtitle,
                periods = periods,
                placed = placed,
                exams = exams,
                weekStart = weekStart,
                themeColor = themeColor.toInt(),
                periodHeightDp = periodHeightDp,
                background = scheme.background.toArgb(),
                surface = scheme.surface.toArgb(),
                onSurface = scheme.onSurface.toArgb(),
                primary = scheme.primary.toArgb(),
                outline = scheme.outline.toArgb(),
                todayHighlight = true,
            ),
            "课表.png",
        )
    }
    KcbApp.instance.container.share.shareImage(file, title, "分享课表")
}

suspend fun shareExamImage(
    context: Context,
    title: String,
    subtitle: String,
    exams: List<ExamEntity>,
    themeColor: Long,
    scheme: ColorScheme,
) {
    val file = withContext(Dispatchers.Default) {
        ScheduleShareImages.writeExams(
            context,
            ExamImageSpec(
                title = title,
                subtitle = subtitle,
                exams = exams,
                themeColor = themeColor.toInt(),
                background = scheme.background.toArgb(),
                surface = scheme.surface.toArgb(),
                onSurface = scheme.onSurface.toArgb(),
                primary = scheme.primary.toArgb(),
                muted = scheme.onSurface.copy(alpha = 0.55f).toArgb(),
            ),
            "考试.png",
        )
    }
    KcbApp.instance.container.share.shareImage(file, title, "分享考试")
}
