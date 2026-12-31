package cn.sysu.kcb.domain

object ExamCardText {
    fun nameMaxLines(
        cardHeightPx: Int,
        nameLinePx: Int,
        reservedPx: Int,
    ): Int {
        if (nameLinePx <= 0) return 0
        val remain = cardHeightPx - reservedPx
        if (remain < nameLinePx) return 0
        return remain / nameLinePx
    }
}
