package com.example

import com.example.ai.AiTextFormatter
import com.example.ai.StyledTextSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiTextFormatterUnitTest {

    private fun plainText(raw: String): String =
        AiTextFormatter.parseToSpans(raw).joinToString("") { it.text }

    @Test
    fun parsesBoldFromScreenshotWithoutAsterisks() {
        val raw = "C'est un super réflexe de t'intéresser à la **distributivité** dès le début !"
        val spans = AiTextFormatter.parseToSpans(raw)

        assertEquals(
            listOf(
                StyledTextSpan("C'est un super réflexe de t'intéresser à la "),
                StyledTextSpan("distributivité", isBold = true),
                StyledTextSpan(" dès le début !")
            ),
            spans
        )
        assertFalse(plainText(raw).contains('*'))
    }

    @Test
    fun parsesBoldInlineLatexMultiplicationFromScreenshot() {
        val raw = "Imagine que tu dois calculer : **\$7 \\times 13\$**."
        val spans = AiTextFormatter.parseToSpans(raw)

        assertEquals(
            listOf(
                StyledTextSpan("Imagine que tu dois calculer : "),
                StyledTextSpan("7 × 13", isBold = true),
                StyledTextSpan(".")
            ),
            spans
        )
        val text = plainText(raw)
        assertFalse(text.contains('*'))
        assertFalse(text.contains('$'))
        assertFalse(text.contains("\\times"))
    }

    @Test
    fun parsesAsteriskBulletsAndLatexEquationsFromScreenshot() {
        val raw = """
            3. **On calcule** les deux petits morceaux séparément :
            * ${'$'}7 \times 10 = 70${'$'}
            * ${'$'}7 \times 3 = 21${'$'}
            4. **On additionne** les deux résultats :
            ${'$'}70 + 21 = 91${'$'}
        """.trimIndent()

        val text = plainText(raw)
        assertFalse(text.contains('*'))
        assertFalse(text.contains('$'))
        assertFalse(text.contains("\\times"))
        assertTrue(text.contains("• 7 × 10 = 70"))
        assertTrue(text.contains("• 7 × 3 = 21"))
        assertTrue(text.contains("70 + 21 = 91"))

        val spans = AiTextFormatter.parseToSpans(raw)
        assertTrue(spans.any { it.isBold && it.text == "On calcule" })
        assertTrue(spans.any { it.isBold && it.text == "On additionne" })
    }

    @Test
    fun parsesStandaloneInlineLatexValuesAndSymbols() {
        val raw = "2. **On distribue** le \$7\$ à chacun des deux morceaux avec un signe \$\\times\$ :\n\$7 \\times (10 + 3) = (7 \\times 10) + (7 \\times 3)\$"
        val text = plainText(raw)

        assertEquals(
            "2. On distribue le 7 à chacun des deux morceaux avec un signe × :\n7 × (10 + 3) = (7 × 10) + (7 × 3)",
            text
        )
    }

    @Test
    fun parsesItalicBoldItalicHeadingsAndInlineCode() {
        val raw = "## Astuce rapide\nC'est *simple*, ***super utile*** et `7 × 8 = 56`."
        val spans = AiTextFormatter.parseToSpans(raw)

        assertTrue(spans.any { it.isBold && it.text == "Astuce rapide" })
        assertTrue(spans.any { it.isItalic && !it.isBold && it.text == "simple" })
        assertTrue(spans.any { it.isBold && it.isItalic && it.text == "super utile" })
        assertTrue(spans.any { it.isBold && it.text == "7 × 8 = 56" })
        val text = plainText(raw)
        assertFalse(text.contains('*'))
        assertFalse(text.contains('#'))
        assertFalse(text.contains('`'))
    }

    @Test
    fun parsesSpacedMultiplicationAndUnclosedStreamingBold() {
        assertEquals("3 × 4 = 12", plainText("3 * 4 = 12"))

        val streamingSpans = AiTextFormatter.parseToSpans("Étape 1 : **On cal")
        assertEquals(
            listOf(
                StyledTextSpan("Étape 1 : "),
                StyledTextSpan("On cal", isBold = true)
            ),
            streamingSpans
        )
        assertFalse(plainText("Étape 1 : **On cal").contains('*'))
    }

    @Test
    fun parsesCommonLatexCommandsAndDelimiters() {
        val raw = "\\frac{6}{2} \\cdot 4 \\div 2 \\text{ euros} \\(3 \\times 5\\) \$\$4 \\times 4 = 16\$\$"
        assertEquals(
            "6 / 2 × 4 ÷ 2  euros 3 × 5 4 × 4 = 16",
            plainText(raw)
        )
    }

    @Test
    fun preservesNormalCurrencyDollarSigns() {
        val raw = "Un livre coûte 10\$ et un stylo 3\$."
        assertEquals(raw, plainText(raw))
    }
}
