package com.example.paxik.ui_config.notes

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp

/** Renders the Markdown source as formatted text while retaining correct cursor/selection offsets. */
class MarkdownVisualTransformation(
    private val spans: List<Span> = emptyList(),
    private val doneColor: Color = Color.Gray
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val source = text.text
        val out = StringBuilder()
        val originalToVisual = IntArray(source.length + 1)
        val visualToOriginal = ArrayList<Int>()
        visualToOriginal.add(0)
        val styles = ArrayList<Triple<Int, Int, SpanStyle>>()

        fun appendOriginal(index: Int) {
            originalToVisual[index] = out.length
            out.append(source[index])
            visualToOriginal.add(index + 1)
        }
        fun markerAt(index: Int): String? = when {
            source.startsWith("**", index) -> "**"
            source.startsWith("~~", index) -> "~~"
            source.startsWith("*", index) -> "*"
            else -> null
        }
        fun matchingClose(marker: String, from: Int): Int {
            val found = source.indexOf(marker, from)
            return found
        }

        var i = 0
        while (i < source.length) {
            originalToVisual[i] = out.length
            val lineStart = i == 0 || source[i - 1] == '\n'
            if (lineStart) {
                val heading = Regex("^#{1,3} ").find(source.substring(i))?.value
                val list = when {
                    source.startsWith("- [ ] ", i) -> "- [ ] "
                    source.startsWith("- [x] ", i, ignoreCase = true) -> source.substring(i, i + 6)
                    source.startsWith("- ", i) -> "- "
                    Regex("^\\d+\\. ").find(source.substring(i)) != null -> Regex("^\\d+\\. ").find(source.substring(i))!!.value
                    else -> null
                }
                if (heading != null) {
                    for (k in i until i + heading.length) originalToVisual[k] = out.length
                    visualToOriginal[visualToOriginal.lastIndex] = i + heading.length
                    i += heading.length
                    val start = out.length
                    while (i < source.length && source[i] != '\n') { appendOriginal(i); i++ }
                    if (out.length > start) {
                        val level = heading.trimEnd().length
                        styles.add(Triple(start, out.length, SpanStyle(fontWeight = FontWeight.Bold, fontSize = when(level) { 1 -> 28.sp; 2 -> 23.sp; else -> 19.sp })))
                    }
                    continue
                }
                if (list != null) {
                    for (k in i until i + list.length) originalToVisual[k] = out.length
                    visualToOriginal[visualToOriginal.lastIndex] = i + list.length
                    val replacement = when {
                        list.startsWith("- [") -> if (list.contains('x', true)) "☑ " else "☐ "
                        list == "- " -> "• "
                        else -> list
                    }
                    val glyphStart = out.length
                    replacement.forEach { ch -> out.append(ch); visualToOriginal.add(i + list.length) }
                    if (list.startsWith("- [")) styles.add(Triple(glyphStart, out.length, SpanStyle(fontWeight = FontWeight.Medium)))
                    i += list.length
                    continue
                }
            }

            val marker = markerAt(i)
            if (marker != null) {
                val close = matchingClose(marker, i + marker.length)
                val emptyPair = close == i + marker.length
                if (close >= 0 || emptyPair) {
                    for (k in i until i + marker.length) originalToVisual[k] = out.length
                    visualToOriginal[visualToOriginal.lastIndex] = i + marker.length
                    if (emptyPair) {
                        for (k in close until close + marker.length) originalToVisual[k] = out.length
                        visualToOriginal[visualToOriginal.lastIndex] = close + marker.length
                        i = close + marker.length
                    } else {
                        val start = out.length
                        i += marker.length
                        while (i < close) { originalToVisual[i] = out.length; appendOriginal(i); i++ }
                        val end = out.length
                        for (k in close until close + marker.length) originalToVisual[k] = end
                        i = close + marker.length
                        val style = when (marker) {
                            "**" -> SpanStyle(fontWeight = FontWeight.Bold)
                            "~~" -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                            else -> SpanStyle(fontStyle = FontStyle.Italic)
                        }
                        if (end > start) styles.add(Triple(start, end, style))
                    }
                    continue
                }
            }
            appendOriginal(i)
            i++
        }
        originalToVisual[source.length] = out.length
        val result = AnnotatedString.Builder(out.toString())
        styles.forEach { (start, end, style) -> if (end > start) result.addStyle(style, start, end) }
        if (spans.isNotEmpty()) {
            val legacy = RichText.buildStyled(source, spans, doneColor)
            legacy.spanStyles.forEach { range ->
                val start = originalToVisual[range.start.coerceIn(0, source.length)]
                val end = originalToVisual[range.end.coerceIn(0, source.length)]
                if (end > start) result.addStyle(range.item, start, end)
            }
        }
        val visualLength = out.length
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = originalToVisual[offset.coerceIn(0, source.length)].coerceIn(0, visualLength)
            override fun transformedToOriginal(offset: Int): Int = visualToOriginal.getOrElse(offset.coerceIn(0, visualToOriginal.lastIndex)) { source.length }.coerceIn(0, source.length)
        }
        return TransformedText(result.toAnnotatedString(), mapping)
    }
}
