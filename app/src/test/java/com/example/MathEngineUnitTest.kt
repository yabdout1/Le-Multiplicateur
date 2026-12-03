package com.example

import com.example.domain.MathEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathEngineUnitTest {

    @Test
    fun tablesZeroToTwentyAreMathematicallyExact() {
        for (table in 0..20) {
            val rows = MathEngine.generateTableRows(table, 20)
            assertEquals(20, rows.size)
            for ((multiplier, product) in rows) {
                assertEquals("Table $table x $multiplier", table * multiplier, product)
            }
        }
    }

    @Test
    fun generatedOptionsAlwaysContainExactAnswerAndFourUniqueValues() {
        val rng = Random(42)
        for (a in 0..20) {
            for (b in listOf(0, 1, 2, 7, 10, 12, 20, 100, 1000)) {
                val options = MathEngine.generateOptions(a, b, rng)
                assertEquals(4, options.size)
                assertEquals(4, options.toSet().size)
                assertTrue(options.all { it >= 0 })
                assertTrue(options.contains(a * b))
            }
        }
    }

    @Test
    fun repeatedAdditionExplanationsAndStepsMatchExactValues() {
        val visual3x4 = MathEngine.buildVisualAdditionText(3, 4)
        assertEquals("3 × 4 = 4 + 4 + 4 = 12", visual3x4)

        val steps = MathEngine.repeatedAdditionSteps(3, 4)
        assertEquals(listOf(4, 8, 12), steps)

        val explanation7x8 = MathEngine.buildErrorExplanation(7, 8)
        assertEquals("7 × 8 = 7 + 7 + 7 + 7 + 7 + 7 + 7 + 7 = 56", explanation7x8.repeatedAddition)

        val zeroRule = MathEngine.buildErrorExplanation(9, 0)
        assertTrue(zeroRule.equation.endsWith("= 0"))

        val powerTen = MathEngine.buildErrorExplanation(14, 1000)
        assertEquals("14 × 1\u00A0000 = 14\u00A0000", powerTen.equation)
    }

    @Test
    fun smartReviewPrioritizesMissedFactsAndProducesExactAnswers() {
        val rng = Random(99)
        val missed = listOf(7 to 8, 9 to 6, 8 to 12)
        repeat(20) {
            val q = MathEngine.generateSmartReviewQuestion(
                prioritizedPairs = missed,
                random = rng
            )
            assertTrue("Expected missed pair, got ${q.a}x${q.b}", (q.a to q.b) in missed)
            assertEquals(q.a * q.b, q.answer)
            assertTrue(q.options.contains(q.answer))
            assertEquals(4, q.options.toSet().size)
        }
    }

    @Test
    fun spokenFrenchPromptIsAccurate() {
        assertEquals("Combien font 7 fois 8 ?", MathEngine.spokenQuestionPrompt(7, 8))
        assertEquals("Combien font 12 fois 1\u00A0000 ?", MathEngine.spokenQuestionPrompt(12, 1000))
    }
}
