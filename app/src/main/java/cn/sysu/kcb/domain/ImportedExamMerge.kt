package cn.sysu.kcb.domain

import cn.sysu.kcb.data.local.ExamEntity

/**
 * 再次从教务导入考试时，跳过与本地手动添加或已改考试对应的新行。
 * 先按 examIndex 配对，再按科目 + 日期 + 开始时间配对。
 */
fun incomingImportedExamsToInsert(
    incoming: List<ExamEntity>,
    retained: List<ExamEntity>,
): List<ExamEntity> {
    if (retained.isEmpty() || incoming.isEmpty()) return incoming
    val matchedRetained = BooleanArray(retained.size)
    val skipIncoming = BooleanArray(incoming.size)

    fun mark(incomingIndex: Int, retainedIndex: Int) {
        skipIncoming[incomingIndex] = true
        matchedRetained[retainedIndex] = true
    }

    for (i in incoming.indices) {
        val examIndex = incoming[i].examIndex?.trim().orEmpty()
        if (examIndex.isEmpty()) continue
        val retainedIndex = retained.indices.firstOrNull { index ->
            !matchedRetained[index] && retained[index].examIndex?.trim() == examIndex
        } ?: continue
        mark(i, retainedIndex)
    }

    for (i in incoming.indices) {
        if (skipIncoming[i]) continue
        val exam = incoming[i]
        val retainedIndex = retained.indices.firstOrNull { index ->
            !matchedRetained[index] &&
                retained[index].subjectName.trim() == exam.subjectName.trim() &&
                retained[index].examDate.trim() == exam.examDate.trim() &&
                retained[index].startTime.trim() == exam.startTime.trim()
        } ?: continue
        mark(i, retainedIndex)
    }

    return incoming.filterIndexed { index, _ -> !skipIncoming[index] }
        .map { it.copy(source = "imported", locallyEdited = false) }
}
