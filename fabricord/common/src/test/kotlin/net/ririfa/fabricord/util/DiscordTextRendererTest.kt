package net.ririfa.fabricord.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DiscordTextRendererTest {
    @Test
    fun `disabling Discord colors keeps bold and Minecraft colors`() {
        val text = MessageFormat.parse("<red><bold>Warning</bold></red>")
        assertEquals("**Warning**", DiscordTextRenderer.render(text, ansiColors = false))
        assertEquals(TextColor.RED, text.spans.single().style.color)
    }

    @Test
    fun `color changes do not break Markdown decorations when colors are disabled`() {
        val text = MessageFormat.parse("<b>Hello <red>red</red><blue>blue</blue> </b>")
        assertEquals("**Hello redblue** ", DiscordTextRenderer.render(text, false))
    }

    @Test
    fun `enabled colors produce an ANSI code block with a final reset`() {
        val text = MessageFormat.parse("<red><bold><u>Warning</u></bold></red>")
        val rendered = DiscordTextRenderer.render(text, ansiColors = true)
        assertEquals("```ansi\n\u001B[0;1;4;31mWarning\u001B[0m\n```", rendered)
    }

    @Test
    fun `colorless messages use normal Discord formatting even with ANSI enabled`() {
        assertEquals("__**Hello**__", DiscordTextRenderer.render(MessageFormat.parse("<u><b>Hello</b></u>"), true))
        assertEquals("**legacy**", DiscordTextRenderer.render(MessageFormat.parse("**legacy**"), true))
    }

    @Test
    fun `all noncolor decorations have Markdown equivalents`() {
        val text = MessageFormat.parse("<i>one</i> <s>two</s>")
        assertEquals("*one* ~~two~~", DiscordTextRenderer.render(text, false))
    }

    @Test
    fun `user backticks cannot escape generated ANSI fences`() {
        val rendered = DiscordTextRenderer.render(MessageFormat.parse("<red>```danger</red>"), true)
        assertTrue(rendered.contains("``\u200B`danger"))
        assertEquals(2, Regex("```").findAll(rendered).count())
    }

    @Test
    fun `long messages split with complete ANSI wrappers and preserve Unicode`() {
        val input = "😀".repeat(1500)
        val chunks = DiscordTextRenderer.chunks(MessageFormat.parse("<red><b>$input</b></red>"), true)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 2000 && it.startsWith("```ansi\n") && it.endsWith("\u001B[0m\n```") })
        val recovered = chunks.joinToString("") { MessageFormat.parse(it).plainText }
        assertEquals(input, recovered)
        assertTrue(chunks.none { it.contains('\uFFFD') })
    }

    @Test
    fun `embed descriptions obey their own limit`() {
        val chunks = DiscordTextRenderer.chunks(MessageFormat.parse("<b>${"a".repeat(5000)}</b>"), false, 4096)
        assertEquals(2, chunks.size)
        assertTrue(chunks.all { it.length <= 4096 && it.startsWith("**") && it.endsWith("**") })
    }

    @Test
    fun `empty formatting does not send an empty Discord message`() {
        assertTrue(DiscordTextRenderer.chunks(MessageFormat.parse("<red></red>"), true).isEmpty())
        assertFalse(DiscordTextRenderer.chunks(MessageFormat.parse("hello"), false).isEmpty())
    }
}
