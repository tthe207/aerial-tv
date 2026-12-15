package app.orchard.tv.settings

import kotlin.random.Random

/**
 * A two-digit by one-digit multiplication challenge used for parental verification.
 * Uses left in 12..99 (excluding multiples of 10) and right in 2..9, allowing both
 * two-digit and three-digit products (24..891).
 */
data class MathChallenge(val left: Int, val right: Int) {
    val answer: Int get() = left * right
    val answerText: String get() = answer.toString()
    val expression: String get() = "$left × $right = ?"

    fun matches(input: String): Boolean = input.trim() == answerText

    companion object {
        private val TWO_DIGITS = (12..99).filter { it % 10 != 0 }
        private val ONE_DIGITS = (2..9).toList()
        private val ALL_PAIRS = buildList {
            for (a in TWO_DIGITS) {
                for (b in ONE_DIGITS) {
                    add(a to b)
                }
            }
        }

        fun next(previous: MathChallenge? = null, random: Random = Random.Default): MathChallenge {
            var candidate: MathChallenge
            do {
                val (a, b) = ALL_PAIRS[random.nextInt(ALL_PAIRS.size)]
                candidate = MathChallenge(a, b)
            } while (candidate == previous)
            return candidate
        }
    }
}
