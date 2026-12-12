package app.orchard.tv.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathChallengeTest {
    @Test
    fun generatedProblemsAreSingleDigitMultiplicationWithTwoDigitProducts() {
        val random = Random(42)
        var previous: MathChallenge? = null
        repeat(200) {
            val current = MathChallenge.next(previous, random)
            assertTrue("left should be 2..9", current.left in 2..9)
            assertTrue("right should be 2..9", current.right in 2..9)
            assertEquals(current.left * current.right, current.answer)
            assertTrue("answer should be 2 digits (10..81)", current.answer in 10..81)
            assertEquals(2, current.answerText.length)
            assertNotEquals("should not repeat consecutive problems", previous, current)
            previous = current
        }
    }

    @Test
    fun matchesAcceptsExactAnswerAndRejectsWrongValues() {
        val challenge = MathChallenge(7, 8)
        assertEquals("7 × 8 = ?", challenge.expression)
        assertTrue(challenge.matches("56"))
        assertTrue(challenge.matches(" 56 "))
        assertFalse(challenge.matches("54"))
        assertFalse(challenge.matches(""))
    }
}
