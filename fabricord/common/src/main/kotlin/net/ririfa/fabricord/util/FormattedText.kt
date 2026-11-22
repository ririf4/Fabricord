package net.ririfa.fabricord.util

enum class TextColor(val rgb: Int, val ansi: Int) {
    BLACK(0x000000, 30), DARK_BLUE(0x0000AA, 34), DARK_GREEN(0x00AA00, 32),
    DARK_AQUA(0x00AAAA, 36), DARK_RED(0xAA0000, 31), DARK_PURPLE(0xAA00AA, 35),
    GOLD(0xFFAA00, 33), GRAY(0xAAAAAA, 37), DARK_GRAY(0x555555, 30),
    BLUE(0x5555FF, 34), GREEN(0x55FF55, 32), AQUA(0x55FFFF, 36),
    RED(0xFF5555, 31), LIGHT_PURPLE(0xFF55FF, 35), YELLOW(0xFFFF55, 33), WHITE(0xFFFFFF, 37);

    companion object {
        fun nearest(rgb: Int): TextColor = entries.minBy { color ->
            listOf(16, 8, 0).sumOf { shift ->
                val difference = ((rgb shr shift) and 255) - ((color.rgb shr shift) and 255)
                difference * difference
            }
        }
    }
}

data class TextStyle(
    val color: TextColor? = null,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underlined: Boolean = false,
    val strikethrough: Boolean = false,
) {
    fun minecraftFormats(emphasize: Boolean = false): List<String> = buildList {
        add((color ?: TextColor.WHITE).name)
        if (bold || emphasize) add("BOLD")
        if (italic) add("ITALIC")
        if (underlined) add("UNDERLINE")
        if (strikethrough) add("STRIKETHROUGH")
    }
}

data class TextSpan(val text: String, val style: TextStyle = TextStyle(), val highlightOnMention: Boolean = false)

data class FormattedText(val spans: List<TextSpan>) {
    val plainText: String get() = spans.joinToString("") { it.text }

    operator fun plus(other: FormattedText): FormattedText = FormattedText(spans + other.spans)

    companion object {
        fun literal(text: String): FormattedText = FormattedText(listOf(TextSpan(text)))
    }
}

object DiscordTextRenderer {
    fun render(text: FormattedText, ansiColors: Boolean): String {
        if (ansiColors && text.spans.any { it.style.color != null }) {
            return buildString {
                append("```ansi\n")
                text.spans.forEach { span ->
                    append("\u001B[0")
                    if (span.style.bold) append(";1")
                    if (span.style.underlined) append(";4")
                    span.style.color?.let { append(';').append(it.ansi) }
                    append('m')
                    // User text must not close the generated ANSI block.
                    append(span.text.replace("```", "``\u200B`"))
                }
                append("\u001B[0m\n```")
            }
        }
        val markdownSpans = mutableListOf<TextSpan>()
        text.spans.forEach { span ->
            val style = span.style.copy(color = null)
            val previous = markdownSpans.lastOrNull()
            if (previous?.style == style) {
                markdownSpans[markdownSpans.lastIndex] = previous.copy(text = previous.text + span.text)
            } else markdownSpans += span.copy(style = style)
        }
        return buildString {
            markdownSpans.forEach { span ->
                val markers = buildString {
                    if (span.style.strikethrough) append("~~")
                    if (span.style.underlined) append("__")
                    if (span.style.bold) append("**")
                    if (span.style.italic) append('*')
                }
                val first = span.text.indexOfFirst { !it.isWhitespace() }
                if (first < 0) append(span.text)
                else {
                    val end = span.text.indexOfLast { !it.isWhitespace() } + 1
                    append(span.text.substring(0, first))
                    append(markers).append(span.text.substring(first, end)).append(markers.reversed())
                    append(span.text.substring(end))
                }
            }
        }
    }

    fun chunks(text: FormattedText, ansiColors: Boolean, limit: Int = 2000): List<String> {
        require(limit >= 64) { "Discord message limit is too small" }
        val result = mutableListOf<String>()
        val current = mutableListOf<TextSpan>()
        fun flush() {
            if (current.isNotEmpty()) {
                val rendered = render(FormattedText(current.toList()), ansiColors)
                if (rendered.isNotBlank()) result += rendered
                current.clear()
            }
        }
        text.spans.forEach { span ->
            var offset = 0
            while (offset < span.text.length) {
                var low = 0
                var high = span.text.length - offset
                while (low < high) {
                    val middle = low + (high - low + 1) / 2
                    val candidate = span.copy(text = span.text.substring(offset, offset + middle))
                    if (render(FormattedText(current + candidate), ansiColors).length <= limit) low = middle
                    else high = middle - 1
                }
                var end = offset + low
                if (
                    end < span.text.length && end > offset &&
                    span.text[end - 1].isHighSurrogate() && span.text[end].isLowSurrogate()
                ) end--
                if (end == offset) {
                    check(current.isNotEmpty()) { "A single formatted character exceeds the Discord message limit" }
                    flush()
                } else {
                    current += span.copy(text = span.text.substring(offset, end))
                    offset = end
                    if (offset < span.text.length) flush()
                }
            }
        }
        flush()
        return result
    }
}
