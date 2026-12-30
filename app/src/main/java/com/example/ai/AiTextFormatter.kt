package com.example.ai

/**
 * Intermediate inline text span produced from Markdown/LaTeX AI output
 * so Compose UI can render bold, italic, headings, and bullets with zero raw markers.
 */
data class StyledTextSpan(
    val text: String,
    val isBold: Boolean = false,
    val isItalic: Boolean = false
)

object AiTextFormatter {

    private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.*)$")
    private val BULLET_REGEX = Regex("^(\\s*)[*\\-]\\s+(.*)$")
    private val DOUBLE_DOLLAR_REGEX = Regex("\\$\\$([\\s\\S]*?)\\$\\$")
    private val INLINE_MATH_PAREN_REGEX = Regex("\\\\\\(([\\s\\S]*?)\\\\\\)")
    private val BLOCK_MATH_BRACKET_REGEX = Regex("\\\\\\[([\\s\\S]*?)\\\\\\]")
    private val SINGLE_DOLLAR_REGEX = Regex("\\$(?!\\s)([^$\\n]+?)(?<!\\s)\\$")
    private val LATEX_WRAPPER_REGEX = Regex("\\\\(?:text|mathrm|mathbf|mathit|textbf|textit|operatorname)\\{([^{}]*)}")
    private val LATEX_FRAC_REGEX = Regex("\\\\frac\\{([^{}]*)}\\{([^{}]*)}")

    private fun replaceLatexCommands(input: String): String {
        var s = input
        repeat(2) {
            s = LATEX_FRAC_REGEX.replace(s) { "${it.groupValues[1]} / ${it.groupValues[2]}" }
            s = LATEX_WRAPPER_REGEX.replace(s) { it.groupValues[1] }
        }
        return s
            .replace("\\times", "×")
            .replace("\\cdot", "×")
            .replace("\\div", "÷")
            .replace("\\approx", "≈")
            .replace("\\neq", "≠")
            .replace("\\ne", "≠")
            .replace("\\leq", "≤")
            .replace("\\le", "≤")
            .replace("\\geq", "≥")
            .replace("\\ge", "≥")
            .replace("\\pm", "±")
            .replace("\\quad", " ")
            .replace("\\qquad", "  ")
            .replace("\\,", " ")
            .replace("\\;", " ")
            .replace("\\:", " ")
            .replace("\\!", "")
            .replace("\\{", "{")
            .replace("\\}", "}")
    }

    /**
     * Converts LaTeX math delimiters/commands, Markdown headings, and asterisk bullets
     * into clean plain French typographic structure before inline style parsing.
     */
    fun normalizeLine(rawLine: String, isHeadingOut: (Boolean) -> Unit): String {
        var line = rawLine

        val headingMatch = HEADING_REGEX.matchEntire(line.trimStart())
        if (headingMatch != null) {
            isHeadingOut(true)
            line = headingMatch.groupValues[2]
        } else {
            isHeadingOut(false)
            val bulletMatch = BULLET_REGEX.matchEntire(line)
            if (bulletMatch != null) {
                line = "${bulletMatch.groupValues[1]}• ${bulletMatch.groupValues[2]}"
            }
        }

        return line
    }

    fun normalizeMathAndDelimiters(raw: String): String {
        var text = raw.replace("\r\n", "\n").replace("\r", "\n")
        text = DOUBLE_DOLLAR_REGEX.replace(text) { replaceLatexCommands(it.groupValues[1].trim()) }
        text = BLOCK_MATH_BRACKET_REGEX.replace(text) { replaceLatexCommands(it.groupValues[1].trim()) }
        text = INLINE_MATH_PAREN_REGEX.replace(text) { replaceLatexCommands(it.groupValues[1].trim()) }
        text = SINGLE_DOLLAR_REGEX.replace(text) { replaceLatexCommands(it.groupValues[1].trim()) }
        // Catch any standalone LaTeX commands even outside $...$ delimiters
        text = replaceLatexCommands(text)
        return text
    }

    /**
     * Parses Markdown inline markers (`***bold italic***`, `**bold**`, `*italic*`,
     * `__bold__`, `_italic_`, `` `code` ``) into styled spans without leaking raw asterisks.
     * Unclosed markers during live streaming are applied gracefully without flickering syntax.
     */
    fun parseToSpans(raw: String): List<StyledTextSpan> {
        if (raw.isEmpty()) return emptyList()

        val normalized = normalizeMathAndDelimiters(raw)
        val lines = normalized.split("\n")
        val result = mutableListOf<StyledTextSpan>()

        lines.forEachIndexed { lineIndex, rawLine ->
            if (lineIndex > 0) {
                result.add(StyledTextSpan("\n"))
            }
            var isHeading = false
            val line = normalizeLine(rawLine) { isHeading = it }
            val lineSpans = parseInlineSpans(line, baseBold = isHeading)
            result.addAll(lineSpans)
        }

        return mergeAdjacentSpans(result)
    }

    private fun parseInlineSpans(line: String, baseBold: Boolean): List<StyledTextSpan> {
        val spans = mutableListOf<StyledTextSpan>()
        val buffer = StringBuilder()
        var bold = baseBold
        var italic = false
        var i = 0

        fun flush() {
            if (buffer.isNotEmpty()) {
                spans.add(StyledTextSpan(buffer.toString(), isBold = bold, isItalic = italic))
                buffer.setLength(0)
            }
        }

        while (i < line.length) {
            when {
                // Triple asterisk ***bold italic***
                line.startsWith("***", i) -> {
                    flush()
                    if (bold && italic) {
                        bold = baseBold
                        italic = false
                    } else {
                        bold = true
                        italic = true
                    }
                    i += 3
                }
                // Double asterisk **bold**
                line.startsWith("**", i) -> {
                    flush()
                    bold = if (bold && !baseBold) false else true
                    i += 2
                }
                // Double underscore __bold__
                line.startsWith("__", i) -> {
                    flush()
                    bold = if (bold && !baseBold) false else true
                    i += 2
                }
                // Backtick inline code `expr`
                line[i] == '`' -> {
                    val closing = line.indexOf('`', i + 1)
                    if (closing != -1) {
                        flush()
                        val codeContent = line.substring(i + 1, closing)
                        spans.add(StyledTextSpan(codeContent, isBold = true, isItalic = italic))
                        i = closing + 1
                    } else {
                        // Streaming unclosed backtick: omit raw backtick
                        i += 1
                    }
                }
                // Single asterisk *italic* (avoid treating "3 * 4" multiplication with spaces on both sides as italic)
                line[i] == '*' -> {
                    val prevChar = line.getOrNull(i - 1)
                    val nextChar = line.getOrNull(i + 1)
                    val isMathTimes = prevChar != null && prevChar.isWhitespace() &&
                        nextChar != null && nextChar.isWhitespace()
                    if (isMathTimes) {
                        buffer.append('×')
                        i += 1
                    } else if (italic) {
                        flush()
                        italic = false
                        i += 1
                    } else {
                        // Only enter italic if there is a closing '*' ahead or we're streaming non-space content
                        val nextNonSpace = nextChar != null && !nextChar.isWhitespace()
                        val hasClosing = line.indexOf('*', i + 1) != -1
                        if (nextNonSpace && hasClosing) {
                            flush()
                            italic = true
                            i += 1
                        } else if (nextNonSpace) {
                            // Likely an unclosed streaming italic token; strip stray '*' without hiding text
                            flush()
                            italic = true
                            i += 1
                        } else {
                            // Stray standalone asterisk marker: drop it
                            i += 1
                        }
                    }
                }
                // Single underscore _italic_ only at word boundaries
                line[i] == '_' -> {
                    val prevChar = line.getOrNull(i - 1)
                    val nextChar = line.getOrNull(i + 1)
                    val prevIsBoundary = prevChar == null || !prevChar.isLetterOrDigit()
                    val nextIsBoundary = nextChar == null || !nextChar.isLetterOrDigit()
                    if (italic && nextIsBoundary) {
                        flush()
                        italic = false
                        i += 1
                    } else if (!italic && prevIsBoundary && nextChar != null && !nextChar.isWhitespace() && line.indexOf('_', i + 1) != -1) {
                        flush()
                        italic = true
                        i += 1
                    } else {
                        buffer.append('_')
                        i += 1
                    }
                }
                else -> {
                    buffer.append(line[i])
                    i += 1
                }
            }
        }
        flush()
        return spans
    }

    private fun mergeAdjacentSpans(spans: List<StyledTextSpan>): List<StyledTextSpan> {
        if (spans.size <= 1) return spans
        val merged = mutableListOf<StyledTextSpan>()
        for (span in spans) {
            if (span.text.isEmpty()) continue
            val last = merged.lastOrNull()
            if (last != null && last.isBold == span.isBold && last.isItalic == span.isItalic) {
                merged[merged.lastIndex] = last.copy(text = last.text + span.text)
            } else {
                merged.add(span)
            }
        }
        return merged
    }
}
