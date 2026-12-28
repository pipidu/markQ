package cn.sysu.kcb.ui.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.sysu.kcb.domain.MarkTimetablePin

@Composable
internal fun MarkTimetableNoteLayer(
    pins: List<MarkTimetablePin>,
    gridW: Dp,
    gridH: Dp,
    headerH: Dp,
    timeW: Dp,
    periodH: Dp,
    periodCount: Int,
    onOpen: (String) -> Unit,
) {
    if (pins.isEmpty() || periodCount <= 0) return
    val colW = (gridW - timeW) / 7
    val stacked = pins.groupBy { it.dayOfWeek to it.periodIndex }
    pins.forEach { pin ->
        val slot = stacked[pin.dayOfWeek to pin.periodIndex].orEmpty()
        val stackIndex = slot.indexOf(pin).coerceAtLeast(0)
        val noteW = (colW - 6.dp).coerceAtLeast(28.dp)
        val noteH = 36.dp
        val x = timeW + colW * (pin.dayOfWeek - 1) + 3.dp + (stackIndex * 4).dp
        val yBase = headerH + periodH * pin.periodIndex + periodH * pin.yFrac
        val y = (yBase + (stackIndex * 10).dp).coerceAtMost(gridH - noteH)
        val fill = Color(pin.color).copy(alpha = 0.92f)
        val ink = if (fill.copy(alpha = 1f).luminance() > 0.55f) Color(0xFF3E2723) else Color.White
        Box(
            Modifier
                .offset(x, y)
                .size(noteW, noteH)
                .shadow(3.dp, RoundedCornerShape(6.dp))
                .clip(RoundedCornerShape(6.dp))
                .background(fill)
                .border(0.6.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                .clickable { onOpen(pin.entryId) }
                .padding(horizontal = 4.dp, vertical = 3.dp),
        ) {
            androidx.compose.foundation.layout.Column {
                Text(
                    pin.title,
                    color = ink,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    pin.body,
                    color = ink.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
