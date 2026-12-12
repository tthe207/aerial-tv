package app.orchard.tv.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathChallengeTest {
    @Test
    fun generatedProblemsAreTwoDigitByOneDigitWithThreeDigitProducts() {
        val random = Random(42)
        var previous: MathChallenge? = null
        repeat(300) {
            val current = MathChallenge.next(previous, random)
            assertTrue("left should be 12..99", current.left in 12..99)
            assertNotEquals("left should not end in 0", 0, current.left % 10)
            assertTrue("right should be 2..9", current.right in 2..9)
            assertEquals(current.left * current.right, current.answer)
            assertTrue("answer should be 3 digits", current.answer in 100..899)
            assertEquals(3, current.answerText.length)
            assertNotEquals("should not repeat consecutive problems", previous, current)
            previous = current
        }
    }

    @Test
    fun matchesAcceptsExactAnswerAndRejectsWrongValues() {
        val challenge = MathChallenge(27, 6)
        assertEquals("27 × 6 = ?", challenge.expression)
        assertTrue(challenge.matches("162"))
        assertTrue(challenge.matches(" 162 "))
        assertFalse(challenge.matches("161"))
        assertFalse(challenge.matches(""))
    }
}
