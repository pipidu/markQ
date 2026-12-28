package com.markq.core

object MarkScopeLists {
    fun tagsForScope(rows: List<Pair<String, String>>, scope: String): List<String> {
        val wanted = MarkScope.normalize(scope)
        return rows.asSequence()
            .filter { MarkScope.normalize(it.second) == wanted }
            .flatMap { MarkTags.decode(it.first).asSequence() }
            .distinctBy { it.lowercase() }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it })
            .toList()
    }

    fun hasScope(scopes: List<String>, scope: String): Boolean {
        val wanted = MarkScope.normalize(scope)
        return scopes.any { MarkScope.normalize(it) == wanted }
    }
}
