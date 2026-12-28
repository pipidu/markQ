package com.markq.core

/**
 * Independent marks are backed up beside the shared MarkQ folder, never inside it.
 * Share codes only carry the shared folder, so teammates who join that way do not
 * pull this path.
 */
object MarkPrivateDav {
    const val DEFAULT_DIR = "MarkQ-private"

    fun resolvedDir(sharedDir: String, privateDir: String): String {
        val shared = sharedDir.trim().trim('/')
        val requested = privateDir.trim().trim('/').ifBlank { DEFAULT_DIR }
        if (shared.isNotEmpty() && requested.equals(shared, ignoreCase = true)) {
            return if (shared.equals(DEFAULT_DIR, ignoreCase = true)) {
                "$DEFAULT_DIR-local"
            } else {
                DEFAULT_DIR
            }
        }
        return requested
    }

    fun collectionUrl(
        sharedServer: String,
        sharedDir: String,
        privateUrl: String,
        privateDir: String,
    ): String {
        val server = privateUrl.trim().ifBlank { sharedServer }
        return NutstoreDav.collectionUrl(server, resolvedDir(sharedDir, privateDir))
    }
}
