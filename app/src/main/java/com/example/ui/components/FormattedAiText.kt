package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.ai.AiTextFormatter

fun buildFormattedAiAnnotatedString(rawText: String): AnnotatedString {
    val spans = AiTextFormatter.parseToSpans(rawText)
    return buildAnnotatedString {
        spans.forEach { span ->
            val start = length
            append(span.text)
            if (span.isBold || span.isItalic) {
                addStyle(
                    style = SpanStyle(
                        fontWeight = if (span.isBold) FontWeight.Bold else null,
                        fontStyle = if (span.isItalic) FontStyle.Italic else null
                    ),
                    start = start,
                    end = length
                )
            }
        }
    }
}

@Composable
fun FormattedAiText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified
) {
    val annotated = remember(text) { buildFormattedAiAnnotatedString(text) }
    Text(
        text = annotated,
        style = style,
        color = color,
        modifier = modifier
    )
}
