package cn.sysu.kcb.ui.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.sysu.kcb.data.local.ExamEntity
import cn.sysu.kcb.domain.ExamTimetable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamDetailSheet(
    exams: List<ExamEntity>,
    onDismiss: () -> Unit,
    bottomInset: Dp = 0.dp,
) {
    if (exams.isEmpty()) return
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = bottomInset.coerceAtLeast(48.dp) + 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (exams.size > 1) {
                Text(
                    "该时段有 ${exams.size} 场考试",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                )
            }
            exams.forEachIndexed { index, exam ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ExamDetailBlock(exam)
            }
        }
    }
}

@Composable
private fun ExamDetailBlock(exam: ExamEntity) {
    val time = listOf(exam.startTime, exam.endTime).filter { it.isNotBlank() }.joinToString("-")
    val tags = listOf(exam.examWeekName, exam.examMode, exam.examStage).filter { it.isNotBlank() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .padding(end = 10.dp)
                    .width(5.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(ExamTimetable.CARD_COLOR)),
            )
            Text(
                exam.subjectName,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                modifier = Modifier.weight(1f),
            )
        }
        DetailLine("类型", "考试")
        if (exam.examDate.isNotBlank() || time.isNotBlank()) {
            DetailLine("时间", listOf(exam.examDate, time).filter { it.isNotBlank() }.joinToString("  "))
        }
        if (exam.classroom.isNotBlank()) DetailLine("地点", exam.classroom)
        if (exam.duration.isNotBlank()) DetailLine("时长", exam.duration)
        if (tags.isNotEmpty()) DetailLine("安排", tags.joinToString(" · "))
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        )
        Text(
            value,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )
    }
}
