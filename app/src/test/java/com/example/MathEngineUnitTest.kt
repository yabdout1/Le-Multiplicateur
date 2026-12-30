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

    @Test
    fun multiplyByTwentyExplanationUsesAssociativityInsteadOfZeroSum() {
        val exp = MathEngine.buildErrorExplanation(15, 20)
        assertEquals("15 × 20 = 300", exp.equation)
        assertEquals("15 × 20 = (15 × 2) × 10 = 30 × 10 = 300", exp.repeatedAddition)
        assertTrue(!exp.repeatedAddition.contains("× 0"))

        val exp14 = MathEngine.buildErrorExplanation(15, 14)
        assertEquals("15 × 14 = (15 × 10) + (15 × 4) = 150 + 60 = 210", exp14.repeatedAddition)
    }

    @Test
    fun specialRulesAvoidImmediateConsecutiveDuplicates() {
        val rng = Random(1234)
        var prev: Pair<Int, Int>? = null
        repeat(100) {
            val q = MathEngine.generateQuestion(
                selectedTables = (1..12).toSet(),
                maxMultiplier = 12,
                includeSpecialRules = true,
                previousPair = prev,
                random = rng
            )
            assertTrue("Immediate duplicate detected: $prev", (q.a to q.b) != prev)
            assertEquals(q.a * q.b, q.answer)
            assertTrue(q.options.contains(q.answer))
            prev = q.a to q.b
        }
    }

    @Test
    fun accuracyStarsAndDurationHelpersAreConsistent() {
        assertEquals(0, MathEngine.calculateAccuracyPercent(0, 0))
        assertEquals(67, MathEngine.calculateAccuracyPercent(2, 3))
        assertEquals(100, MathEngine.calculateAccuracyPercent(10, 10))

        assertEquals(0, MathEngine.calculateStarsForChallenge(4))
        assertEquals(1, MathEngine.calculateStarsForChallenge(5))
        assertEquals(2, MathEngine.calculateStarsForChallenge(10))
        assertEquals(3, MathEngine.calculateStarsForChallenge(20))

        assertEquals("00:00", MathEngine.formatDuration(-5))
        assertEquals("00:45", MathEngine.formatDuration(45))
        assertEquals("02:05", MathEngine.formatDuration(125))

        assertEquals("1 × 1\u00A0000 = 1\u00A0000", MathEngine.buildVisualAdditionText(1, 1000))
        assertEquals("0 × 1\u00A0000 = 0 (aucun groupe)", MathEngine.buildVisualAdditionText(0, 1000))
        assertTrue(MathEngine.instantCorrectPraise(-3).isNotBlank())
    }
}
