package app.bouffetrack.domain.util

object SemVerComparator {

    /**
     * Retourne true si [candidateTag] (ex: "v0.2.0" ou "0.2.0") est strictement plus récent que [currentVersion].
     */
    fun isNewer(candidateTag: String, currentVersion: String): Boolean {
        val candidate = parse(candidateTag)
        val current = parse(currentVersion)
        val maxLen = maxOf(candidate.size, current.size)
        for (i in 0 until maxLen) {
            val c = candidate.getOrElse(i) { 0 }
            val cur = current.getOrElse(i) { 0 }
            if (c != cur) return c > cur
        }
        return false
    }

    private fun parse(raw: String): List<Int> {
        val clean = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return clean.split(".").map { it.toIntOrNull() ?: 0 }
    }
}
