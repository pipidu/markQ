package com.markq.core

import java.time.Instant

data class MarkAttachment(
    val id: String,
    val name: String,
    val mime: String,
    val kind: String,
    val size: Long,
    val sha256: String,
)

data class MarkEntry(
    val id: String,
    val occurredAt: Instant,
    val createdAt: Instant,
    val contentUpdatedAt: Instant,
    val statusUpdatedAt: Instant,
    val text: String,
    val createdBy: String,
    val updatedBy: String,
    val completed: Boolean = false,
    val completedBy: String? = null,
    val completedAt: Instant? = null,
    val deleted: Boolean = false,
    val deletedBy: String? = null,
    val deletedAt: Instant? = null,
    val color: String? = null,
    val tags: List<String> = emptyList(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val placeName: String? = null,
    val attachments: List<MarkAttachment> = emptyList(),
    val targetAt: Instant? = null,
    val showOccurredOnTimetable: Boolean = false,
    val showTargetOnTimetable: Boolean = false,
    val remindOnTarget: Boolean = false,
    val scope: String = MarkScope.SHARED,
) {
    fun tieBreakKey(): String =
        listOf(
            updatedBy,
            text,
            occurredAt.toString(),
            color.orEmpty(),
            MarkTags.encode(tags),
            latitude?.toString().orEmpty(),
            longitude?.toString().orEmpty(),
            placeName.orEmpty(),
            targetAt?.toString().orEmpty(),
            showOccurredOnTimetable.toString(),
            showTargetOnTimetable.toString(),
            remindOnTarget.toString(),
            MarkScope.normalize(scope),
            completed.toString(),
            deleted.toString(),
            completedBy.orEmpty(),
            deletedBy.orEmpty(),
            attachments.joinToString { it.id + it.sha256 },
        ).joinToString("|")
}

object EntryMerge {
    fun merge(local: MarkEntry, remote: MarkEntry): MarkEntry {
        require(local.id == remote.id) { "Cannot merge different entries" }
        val content = pick(local, remote) { it.contentUpdatedAt }
        val status = pick(local, remote) { it.statusUpdatedAt }
        return MarkEntry(
            id = local.id,
            occurredAt = content.occurredAt,
            createdAt = min(local.createdAt, remote.createdAt),
            contentUpdatedAt = content.contentUpdatedAt,
            statusUpdatedAt = status.statusUpdatedAt,
            text = content.text,
            createdBy = olderAuthor(local, remote),
            updatedBy = newestAuthor(content, status),
            completed = status.completed,
            completedBy = status.completedBy,
            completedAt = status.completedAt,
            deleted = status.deleted,
            deletedBy = status.deletedBy,
            deletedAt = status.deletedAt,
            color = content.color,
            tags = content.tags,
            latitude = content.latitude,
            longitude = content.longitude,
            placeName = content.placeName,
            attachments = content.attachments,
            targetAt = content.targetAt,
            showOccurredOnTimetable = content.showOccurredOnTimetable,
            showTargetOnTimetable = content.showTargetOnTimetable,
            remindOnTarget = content.remindOnTarget,
            scope = MarkScope.normalize(content.scope),
        )
    }

    private fun pick(
        local: MarkEntry,
        remote: MarkEntry,
        time: (MarkEntry) -> Instant,
    ): MarkEntry {
        val lt = time(local)
        val rt = time(remote)
        return when {
            lt > rt -> local
            rt > lt -> remote
            local.tieBreakKey() >= remote.tieBreakKey() -> local
            else -> remote
        }
    }

    private fun min(a: Instant, b: Instant): Instant = if (a <= b) a else b

    private fun olderAuthor(local: MarkEntry, remote: MarkEntry): String =
        if (local.createdAt <= remote.createdAt) local.createdBy else remote.createdBy

    private fun newestAuthor(content: MarkEntry, status: MarkEntry): String =
        if (content.contentUpdatedAt >= status.statusUpdatedAt) content.updatedBy else status.updatedBy
}
