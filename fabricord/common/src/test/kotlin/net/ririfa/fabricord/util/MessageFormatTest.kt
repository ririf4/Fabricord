package net.ririfa.fabricord.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MessageFormatTest {
    @Test
    fun `nested tags restore the enclosing style`() {
        val text = MessageFormat.parse("<red>A<bold>B</bold>C</red>D")
        assertEquals("ABCD", text.plainText)
        assertEquals(listOf(TextColor.RED, TextColor.RED, TextColor.RED, null), text.spans.map { it.style.color })
        assertEquals(listOf(false, true, false, false), text.spans.map { it.style.bold })
    }

    @Test
    fun `legacy placeholders and literal identity values remain supported`() {
        val text = MessageFormat.render(
            "<bold>%PLAYER%</bold>: {message} {missing}",
            mapOf("player" to "<red>Alex</red>", "MESSAGE" to "<green>Hello</green>"),
        )
        assertEquals("<red>Alex</red>: Hello {missing}", text.plainText)
        assertEquals(TextColor.GREEN, text.spans.first { it.text == "Hello" }.style.color)
        assertTrue(text.spans.first().style.bold)
        assertEquals(null, text.spans.first().style.color)
    }

    @Test
    fun `message formatting cannot reset the surrounding template`() {
        val text = MessageFormat.render("<red><b>{message} tail</b></red>", mapOf("message" to "<reset>x"))
        assertTrue(text.spans.all { it.style.bold && it.style.color == TextColor.RED })
    }

    @Test
    fun `unknown and escaped tags remain readable`() {
        val text = MessageFormat.parse("<unknown>x</unknown> \\<red> <@123> {message}")
        assertEquals("<unknown>x</unknown> <red> <@123> {message}", text.plainText)
        assertTrue(text.spans.all { it.style == TextStyle() })
    }

    @Test
    fun `generator ANSI fences colors and resets are imported`() {
        val text = MessageFormat.parse("```ansi\n\u001B[1;31mRed\u001B[0m plain\n```")
        assertEquals("Red plain", text.plainText)
        assertEquals(TextStyle(color = TextColor.DARK_RED, bold = true), text.spans.first().style)
        assertEquals(TextStyle(), text.spans.last().style)
    }

    @Test
    fun `extended ANSI colors are mapped and background parameters do not become styles`() {
        val text = MessageFormat.parse("\u001B[38;2;255;85;85;48;5;1mred\u001B[22;39m white")
        assertEquals(TextColor.RED, text.spans.first().style.color)
        assertFalse(text.spans.first().style.bold)
        assertEquals(null, text.spans.last().style.color)
        assertEquals(TextColor.RED, MessageFormat.parse("<#ff5555>x</#ff5555>").spans.single().style.color)
    }

    @Test
    fun `unsupported terminal controls are discarded`() {
        assertEquals("Hello", MessageFormat.parse("\u001B[2JHe\u001B]0;title\u0007llo").plainText)
    }

    @Test
    fun `minecraft keeps prefix colors and mention emphasis while honoring explicit colors`() {
        val text = MessageFormat.render(
            "[Discord] {user} » <red>{message}</red>",
            mapOf("user" to "Alex", "message" to "<u>Hi</u>"),
            minecraftChat = true,
        )
        assertEquals(TextColor.AQUA, text.spans.first().style.color)
        val message = text.spans.last()
        assertEquals(TextColor.RED, message.style.color)
        assertTrue(message.highlightOnMention)
        assertEquals(listOf("RED", "BOLD", "UNDERLINE"), message.style.minecraftFormats(emphasize = true))
        assertFalse(text.spans.first().highlightOnMention)
    }

    @Test
    fun `Discord username colors do not change prefix separator or message colors`() {
        val text = MessageFormat.render(
            "[Discord{role_prefix}] <gold>{user}</gold> » {message}",
            mapOf("user" to "Alex", "role_prefix" to " | Admin", "message" to "Hello"),
            minecraftChat = true,
        )

        assertEquals("[Discord | Admin] Alex » Hello", text.plainText)
        assertEquals(TextColor.AQUA, text.spans.first().style.color)
        val username = text.spans.first { "Alex" in it.text }
        assertEquals(listOf("GOLD"), username.style.minecraftFormats())
        assertFalse(username.highlightOnMention)
        assertEquals(TextColor.AQUA, text.spans.first { " » " in it.text }.style.color)
        assertEquals(TextColor.WHITE, text.spans.last().style.color)
        assertTrue(text.spans.last().highlightOnMention)
    }

    @Test
    fun `Discord username colors support hex legacy placeholders and literal display names`() {
        val displayName = "<red>Alex</red>"
        val text = MessageFormat.render(
            "[Discord] <#55ff55><bold>%USER%</bold></#55ff55> » {message}",
            mapOf("user" to displayName, "message" to "Hello"),
            minecraftChat = true,
        )

        assertEquals("[Discord] $displayName » Hello", text.plainText)
        val username = text.spans.first { displayName in it.text }
        assertEquals(listOf("GREEN", "BOLD"), username.style.minecraftFormats())
        assertEquals(TextColor.AQUA, text.spans.first().style.color)
        assertEquals(TextColor.WHITE, text.spans.last().style.color)
        assertFalse(text.spans.last().style.bold)
    }

    @Test
    fun `template values do not recursively expand placeholders`() {
        val text = MessageFormat.render("{message}", mapOf("message" to "{player}", "player" to "Alex"))
        assertEquals("{player}", text.plainText)
    }
}
