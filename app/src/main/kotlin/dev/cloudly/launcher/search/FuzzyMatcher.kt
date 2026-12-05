package dev.cloudly.launcher.search

object FuzzyMatcher {

    fun score(query: String, label: String): Int {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 0
        val target = label.lowercase()
        val direct = subsequenceScore(q, target)
        if (q.all { it.isDigit() }) {
            return maxOf(direct, t9Score(q, target))
        }
        return direct
    }

    private fun subsequenceScore(query: String, target: String): Int {
        var qi = 0
        var score = 0
        var lastMatch = -2
        for (i in target.indices) {
            if (qi == query.length) break
            if (target[i] == query[qi]) {
                score += 10
                if (i == 0 || !target[i - 1].isLetterOrDigit()) score += 14
                if (i == lastMatch + 1) score += 8
                if (i < 3) score += 4
                lastMatch = i
                qi++
            }
        }
        if (qi < query.length) return Int.MIN_VALUE
        return score - target.length
    }

    private fun t9Score(query: String, target: String): Int {
        var qi = 0
        for (char in target) {
            if (qi == query.length) break
            val digit = t9(char) ?: continue
            if (digit == query[qi]) qi++
        }
        return if (qi == query.length) 15 - target.length else Int.MIN_VALUE
    }

    private fun t9(char: Char): Char? = when (char) {
        in 'a'..'c' -> '2'
        in 'd'..'f' -> '3'
        in 'g'..'i' -> '4'
        in 'j'..'l' -> '5'
        in 'm'..'o' -> '6'
        in 'p'..'s' -> '7'
        in 't'..'v' -> '8'
        in 'w'..'z' -> '9'
        else -> null
    }
}
