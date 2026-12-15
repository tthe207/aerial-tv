package app.orchard.tv.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathChallengeTest {
    @Test
    fun generatedProblemsAreTwoDigitByOneDigitAllowingTwoOrThreeDigitProducts() {
        val random = Random(42)
        var previous: MathChallenge? = null
        var sawTwoDigit = false
        var sawThreeDigit = false
        repeat(300) {
            val current = MathChallenge.next(previous, random)
            assertTrue("left should be 12..99", current.left in 12..99)
            assertNotEquals("left should not end in 0", 0, current.left % 10)
            assertTrue("right should be 2..9", current.right in 2..9)
            assertEquals(current.left * current.right, current.answer)
            assertTrue("answer should be 24..891", current.answer in 24..891)
            assertTrue("answer should be 2 or 3 digits", current.answerText.length in 2..3)
            if (current.answerText.length == 2) sawTwoDigit = true
            if (current.answerText.length == 3) sawThreeDigit = true
            assertNotEquals("should not repeat consecutive problems", previous, current)
            previous = current
        }
        assertTrue("should include two-digit products", sawTwoDigit)
        assertTrue("should include three-digit products", sawThreeDigit)
    }

    @Test
    fun matchesAcceptsTwoAndThreeDigitAnswers() {
        val twoDigit = MathChallenge(14, 6)
        assertEquals("14 × 6 = ?", twoDigit.expression)
        assertTrue(twoDigit.matches("84"))
        assertFalse(twoDigit.matches("83"))

        val threeDigit = MathChallenge(27, 6)
        assertEquals("27 × 6 = ?", threeDigit.expression)
        assertTrue(threeDigit.matches("162"))
        assertTrue(threeDigit.matches(" 162 "))
        assertFalse(threeDigit.matches("161"))
        assertFalse(threeDigit.matches(""))
    }
}
