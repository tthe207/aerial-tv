package app.orchard.tv.settings

import app.orchard.tv.settings.PinyinCheck.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PinyinCheckTest {
    private var clock = 5_000L
    private val check = PinyinCheck({ clock }, Random(7))

    private fun right() = check.answer(check.challenge.answer)
    private fun wrong() = check.answer(check.challenge.options.first { it != check.challenge.answer })

    @Test
    fun everyFamilyCanFillAQuestion() {
        val readings = HashMap<Char, String>()
        for (family in PinyinBank.families) {
            val name = family.joinToString("") { it.char.toString() }
            assertEquals("repeated character in $name", family.size, family.map { it.char }.toSet().size)
            assertTrue("too few readings in $name", family.map { it.toneless }.toSet().size >= PinyinChallenge.OPTIONS)
            for (e in family) {
                assertTrue("not a Chinese character: ${e.char}", e.char in '\u4e00'..'\u9fff')
                assertTrue("no reading for ${e.char}", e.toneless.isNotEmpty())
                assertEquals("two readings for ${e.char}", e.pinyin, readings.getOrPut(e.char) { e.pinyin })
            }
        }
        assertTrue("the bank is small: ${readings.size}", readings.size >= 400)
    }

    @Test
    fun exactlyOneOptionIsRight() {
        val readings = PinyinBank.families.flatten().associate { it.char to it }
        val random = Random(42)
        var previous: PinyinChallenge? = null
        repeat(5_000) {
            val q = PinyinChallenge.next(previous, random)
            assertEquals(PinyinChallenge.OPTIONS, q.options.toSet().size)
            assertEquals(listOf(q.answer), q.options.filter { readings.getValue(it).pinyin == q.pinyin })
            assertEquals(PinyinChallenge.OPTIONS, q.options.map { readings.getValue(it).toneless }.toSet().size)
            assertNotEquals(previous?.answer, q.answer)
            previous = q
        }
    }

    @Test
    fun threeInARowPass() {
        assertEquals(Result.Next, right())
        assertEquals(Result.Next, right())
        assertEquals(2, check.solved)
        assertEquals(Result.Passed, right())
        assertEquals(0, check.solved)
    }

    @Test
    fun aWrongAnswerStartsOverAndPauses() {
        right()
        right()
        assertEquals(Result.Wrong, wrong())
        assertEquals(0, check.solved)
        assertEquals(10_000L, check.restMs)
        // Even the right answer does nothing during the pause, nor does opening the panel again.
        check.restart()
        assertEquals(Result.Resting, right())
        clock += 10_000L
        assertEquals(0L, check.restMs)
        assertEquals(Result.Next, right())
    }

    @Test
    fun pausesGrowAndAreForgotten() {
        for (expected in listOf(10_000L, 20_000L, 30_000L, 60_000L, 60_000L)) {
            assertEquals(Result.Wrong, wrong())
            assertEquals(expected, check.restMs)
            clock += expected
        }
        clock += PinyinCheck.FORGET_MS + 1
        wrong()
        assertEquals(10_000L, check.restMs)
        clock += 10_000L
        repeat(PinyinCheck.ROUNDS) { right() }
        wrong()
        assertEquals(10_000L, check.restMs)
    }

    @Test
    fun anAbandonedRunExpires() {
        right()
        right()
        clock += PinyinCheck.ABANDON_MS
        check.expire()
        assertEquals(2, check.solved)
        clock += 1
        check.expire()
        assertEquals(0, check.solved)
    }
}
