package cn.sysu.kcb.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ExamCardTextTest {
    @Test
    fun timeAndPlaceKeepTheirLinesBeforeTheName() {
        val nameLinePx = 12
        val reservedPx = 10 + 20
        assertEquals(2, ExamCardText.nameMaxLines(cardHeightPx = 58, nameLinePx = nameLinePx, reservedPx = reservedPx))
    }

    @Test
    fun tightCardDropsTheNameSoTimeAndPlaceStayComplete() {
        assertEquals(0, ExamCardText.nameMaxLines(cardHeightPx = 28, nameLinePx = 12, reservedPx = 30))
    }
}
