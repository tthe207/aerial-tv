package app.orchard.tv.settings

import kotlin.random.Random

/**
 * A single-digit by single-digit multiplication challenge used for parental verification.
 * Uses factors in 2..9 with two-digit products (10..81) so every answer requires two digits
 * and skips trivial x1 or single-digit products like 2 x 2 = 4.
 */
data class MathChallenge(val left: Int, val right: Int) {
    val answer: Int get() = left * right
    val answerText: String get() = answer.toString()
    val expression: String get() = "$left × $right = ?"

    fun matches(input: String): Boolean = input.trim() == answerText

    companion object {
        private val DIGITS = (2..9).toList()
        private val ALL_PAIRS = buildList {
            for (a in DIGITS) {
                for (b in DIGITS) {
                    if (a * b >= 10) add(a to b)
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
