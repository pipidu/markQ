package com.markq.core

data class PersonRecord(
    val nickname: String,
    val kcbTimetable: Boolean = false,
    val sharedMarks: Int = 0,
    val independentMarks: Int = 0,
    val templates: Int = 0,
) {
    val totalMarks: Int get() = sharedMarks + independentMarks
}

object PeopleIndex {
    fun merge(
        kcbNicknames: Collection<String>,
        markAuthors: Collection<Pair<String, String>>,
        templateAuthors: Collection<String>,
    ): List<PersonRecord> {
        val rows = linkedMapOf<String, PersonRecord>()
        fun key(raw: String): String = raw.trim().lowercase()
        fun touch(raw: String): PersonRecord? {
            val name = raw.trim()
            if (name.isEmpty()) return null
            val id = key(name)
            return rows.getOrPut(id) { PersonRecord(nickname = name) }
        }
        for (nickname in kcbNicknames) {
            val current = touch(nickname) ?: continue
            rows[key(nickname)] = current.copy(kcbTimetable = true)
        }
        for ((author, scope) in markAuthors) {
            val current = touch(author) ?: continue
            rows[key(author)] = if (MarkScope.isIndependent(scope)) {
                current.copy(independentMarks = current.independentMarks + 1)
            } else {
                current.copy(sharedMarks = current.sharedMarks + 1)
            }
        }
        for (author in templateAuthors) {
            val current = touch(author) ?: continue
            rows[key(author)] = current.copy(templates = current.templates + 1)
        }
        return rows.values.sortedBy { it.nickname.lowercase() }
    }

    fun matches(createdBy: String, nickname: String): Boolean =
        createdBy.trim().equals(nickname.trim(), ignoreCase = true)
}
