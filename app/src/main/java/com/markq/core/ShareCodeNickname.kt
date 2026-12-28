package com.markq.core

object ShareCodeNickname {
    fun keepExisting(existing: String, incoming: String): String {
        val local = existing.trim()
        return if (local.isNotEmpty()) local else incoming.trim()
    }

    fun firstExisting(vararg candidates: String): String {
        for (candidate in candidates) {
            val value = candidate.trim()
            if (value.isNotEmpty()) return value
        }
        return ""
    }

    fun skipOccupancyCheck(migrationMode: Boolean): Boolean = migrationMode
}
