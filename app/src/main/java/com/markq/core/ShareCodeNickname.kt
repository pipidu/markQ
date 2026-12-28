package com.markq.core

object ShareCodeNickname {
    fun keepExisting(existing: String, incoming: String): String {
        val local = existing.trim()
        return if (local.isNotEmpty()) local else incoming.trim()
    }

    fun nicknameForShareJoin(existing: String, incoming: String, migrationMode: Boolean): String {
        return if (skipOccupancyCheck(migrationMode)) {
            incoming.trim().ifBlank { existing.trim() }
        } else {
            keepExisting(existing, incoming)
        }
    }

    fun skipOccupancyCheck(migrationMode: Boolean): Boolean = migrationMode
}
