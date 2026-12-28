package com.markq.core

object MarkScope {
    const val SHARED = "shared"
    const val INDEPENDENT = "independent"

    fun normalize(raw: String?): String =
        if (raw?.trim().equals(INDEPENDENT, ignoreCase = true)) INDEPENDENT else SHARED

    fun isIndependent(raw: String?): Boolean = normalize(raw) == INDEPENDENT

    fun isShared(raw: String?): Boolean = !isIndependent(raw)
}
