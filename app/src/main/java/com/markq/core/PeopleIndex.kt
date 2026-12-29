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
    fun kcbPeople(nicknames: Collection<String>): List<PersonRecord> {
        val rows = linkedMapOf<String, PersonRecord>()
        for (raw in nicknames) {
            val name = raw.trim()
            if (name.isEmpty()) continue
            rows.putIfAbsent(name.lowercase(), PersonRecord(nickname = name, kcbTimetable = true))
        }
        return rows.values.sortedBy { it.nickname.lowercase() }
    }

    fun markqPeople(
        markAuthors: Collection<Pair<String, String>>,
        templateAuthors: Collection<String>,
    ): List<PersonRecord> {
        val rows = linkedMapOf<String, PersonRecord>()
        fun touch(raw: String): PersonRecord? {
            val name = raw.trim()
            if (name.isEmpty()) return null
            return rows.getOrPut(name.lowercase()) { PersonRecord(nickname = name) }
        }
        for ((author, scope) in markAuthors) {
            val current = touch(author) ?: continue
            rows[author.trim().lowercase()] = if (MarkScope.isIndependent(scope)) {
                current.copy(independentMarks = current.independentMarks + 1)
            } else {
                current.copy(sharedMarks = current.sharedMarks + 1)
            }
        }
        for (author in templateAuthors) {
            val current = touch(author) ?: continue
            rows[author.trim().lowercase()] = current.copy(templates = current.templates + 1)
        }
        return rows.values.sortedBy { it.nickname.lowercase() }
    }

    fun matches(createdBy: String, nickname: String): Boolean =
        createdBy.trim().equals(nickname.trim(), ignoreCase = true)
}
