package net.ririfa.fabricord.util

import java.util.Locale

/** Shared tag/ANSI parsing. Placeholder values are literal unless explicitly marked as formatted message text. */
object MessageFormat {
    private val token = Regex("""\\[<\\]|<[^<>\r\n]{1,64}>|\u001B(?:\[[0-?]*[ -/]*[@-~]|][^\u0007\u001B]*(?:\u0007|\u001B\\)|.)|\{([A-Za-z0-9_.-]+)}|%([A-Za-z0-9_.-]+)%""")
    private val sgrSequence = Regex("\\u001B\\[[0-9;]*m")
    private val ansiBlock = Regex("```ansi\\r?\\n([\\s\\S]*?)\\r?\\n?```", RegexOption.IGNORE_CASE)
    private val ansiColors = listOf(
        TextColor.BLACK, TextColor.DARK_RED, TextColor.DARK_GREEN, TextColor.GOLD,
        TextColor.DARK_BLUE, TextColor.DARK_PURPLE, TextColor.DARK_AQUA, TextColor.GRAY,
    )
    private val brightColors = listOf(
        TextColor.DARK_GRAY, TextColor.RED, TextColor.GREEN, TextColor.YELLOW,
        TextColor.BLUE, TextColor.LIGHT_PURPLE, TextColor.AQUA, TextColor.WHITE,
    )

    fun parse(text: String): FormattedText = render(text, emptyMap())

    fun render(
        template: String,
        values: Map<String, Any?>,
        minecraftChat: Boolean = false,
    ): FormattedText = Parser(
        values.mapKeys { it.key.lowercase(Locale.ROOT) }, minecraftChat,
    ).parse(template, TextStyle(), false)

    private class Parser(
        val values: Map<String, Any?>,
        val minecraftChat: Boolean,
    ) {
        fun parse(source: String, initial: TextStyle, inMessage: Boolean): FormattedText {
            val text = ansiBlock.replace(source) { it.groupValues[1] }
            val spans = mutableListOf<TextSpan>()
            val stack = mutableListOf<Pair<String, TextStyle>>()
            var style = initial
            var afterMessage = inMessage
            fun append(raw: String, applied: TextStyle = style) {
                val clean = raw.filter { !it.isISOControl() || it == '\n' || it == '\t' }
                if (clean.isEmpty()) return
                val actual = if (minecraftChat && applied.color == null) {
                    applied.copy(color = if (afterMessage) TextColor.WHITE else TextColor.AQUA)
                } else applied
                val previous = spans.lastOrNull()
                if (previous != null && previous.style == actual && previous.highlightOnMention == afterMessage) {
                    spans[spans.lastIndex] = previous.copy(text = previous.text + clean)
                } else spans += TextSpan(clean, actual, afterMessage)
            }
            var offset = 0
            token.findAll(text).forEach { match ->
                append(text.substring(offset, match.range.first))
                val raw = match.value
                when {
                    raw.startsWith('\\') -> append(raw.substring(1))
                    raw.startsWith('\u001B') -> {
                        if (sgrSequence.matches(raw)) style = sgr(style, initial, raw.substring(2, raw.length - 1))
                    }
                    raw.startsWith('<') -> {
                        val tag = raw.substring(1, raw.length - 1).lowercase(Locale.ROOT)
                        when {
                            tag == "br" -> append("\n")
                            tag == "reset" -> {
                                style = initial
                                stack.clear()
                            }
                            tag.startsWith('/') -> {
                                val name = canonical(tag.substring(1))
                                if (stack.lastOrNull()?.first == name) style = stack.removeAt(stack.lastIndex).second
                                else append(raw)
                            }
                            else -> {
                                val changed = tagStyle(style, tag)
                                if (changed == null) append(raw)
                                else {
                                    stack += canonical(tag) to style
                                    style = changed
                                }
                            }
                        }
                    }
                    else -> {
                        val key = (match.groups[1]?.value ?: match.groups[2]?.value).orEmpty().lowercase(Locale.ROOT)
                        val value = values[key]
                        if (value == null) append(raw)
                        else {
                            if (key == "message") afterMessage = true
                            if (key == "message") {
                                val nested = Parser(emptyMap(), minecraftChat).parse(value.toString(), style, afterMessage)
                                spans += nested.spans
                            } else append(value.toString())
                        }
                    }
                }
                offset = match.range.last + 1
            }
            append(text.substring(offset))
            return FormattedText(spans)
        }
    }

    private fun canonical(tag: String): String = when (tag) {
        "b" -> "bold"
        "i" -> "italic"
        "u" -> "underline"
        "s" -> "strikethrough"
        else -> tag
    }

    private fun tagStyle(style: TextStyle, tag: String): TextStyle? = when (canonical(tag)) {
        "bold" -> style.copy(bold = true)
        "italic" -> style.copy(italic = true)
        "underline" -> style.copy(underlined = true)
        "strikethrough" -> style.copy(strikethrough = true)
        else -> {
            val color = TextColor.entries.firstOrNull { it.name.equals(tag, ignoreCase = true) }
                ?: tag.takeIf { it.matches(Regex("#[0-9a-f]{6}")) }?.substring(1)?.toInt(16)?.let(TextColor::nearest)
            color?.let { style.copy(color = it) }
        }
    }

    private fun sgr(current: TextStyle, initial: TextStyle, parameters: String): TextStyle {
        val codes = parameters.split(';').map { if (it.isEmpty()) 0 else it.toIntOrNull() ?: -1 }
        var style = current
        var index = 0
        while (index < codes.size) {
            when (val code = codes[index++]) {
                0 -> style = initial
                1 -> style = style.copy(bold = true)
                3 -> style = style.copy(italic = true)
                4 -> style = style.copy(underlined = true)
                9 -> style = style.copy(strikethrough = true)
                22 -> style = style.copy(bold = false)
                23 -> style = style.copy(italic = false)
                24 -> style = style.copy(underlined = false)
                29 -> style = style.copy(strikethrough = false)
                in 30..37 -> style = style.copy(color = ansiColors[code - 30])
                in 90..97 -> style = style.copy(color = brightColors[code - 90])
                39 -> style = style.copy(color = initial.color)
                38, 48 -> {
                    val mode = codes.getOrNull(index++)
                    val rgb = when (mode) {
                        2 -> {
                            val rgb = codes.drop(index).take(3)
                            index += 3
                            if (rgb.size == 3 && rgb.all { it in 0..255 }) (rgb[0] shl 16) or (rgb[1] shl 8) or rgb[2] else null
                        }
                        5 -> codes.getOrNull(index++)?.let(::indexedColor)
                        else -> null
                    }
                    if (code == 38 && rgb != null) style = style.copy(color = TextColor.nearest(rgb))
                }
            }
        }
        return style
    }

    private fun indexedColor(index: Int): Int? = when (index) {
        in 0..7 -> ansiColors[index].rgb
        in 8..15 -> brightColors[index - 8].rgb
        in 16..231 -> {
            val steps = listOf(0, 95, 135, 175, 215, 255)
            val cube = index - 16
            (steps[cube / 36] shl 16) or (steps[(cube / 6) % 6] shl 8) or steps[cube % 6]
        }
        in 232..255 -> (8 + (index - 232) * 10) * 0x010101
        else -> null
    }
}
