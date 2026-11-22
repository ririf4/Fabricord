package net.ririfa.fabricord.discord

import net.ririfa.fabricord.config.EmbedColorsLoader
import net.ririfa.fabricord.config.FConfig
import net.ririfa.fabricord.config.LogChannelType
import net.ririfa.fabricord.util.MessageFormat
import java.awt.Color
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiscordEventEmbedsTest {
    @Test
    fun `configured border colors retain full RGB precision without changing message text colors`() {
        val config = FConfig(embedColors = EmbedColorsLoader().load(mapOf(
            "SERVER_START" to "#123456",
            "JOIN" to "#123456",
        )))
        val message = MessageFormat.parse("<red><bold>Hello</bold></red>")
        listOf(LogChannelType.ServerStart, LogChannelType.Join).forEach { event ->
            val embed = DiscordEventEmbeds.render(message, config.embedColorFor(event, Color.GREEN), true).single()
            assertEquals(0x123456, embed.toData().getInt("color"))
            assertEquals("```ansi\n\u001B[0;1;31mHello\u001B[0m\n```", embed.description)
        }
    }

    @Test
    fun `black and white overrides are serialized as explicit border colors`() {
        val config = FConfig(embedColors = EmbedColorsLoader().load(mapOf("JOIN" to "#000000", "LEAVE" to "#FFFFFF")))
        mapOf(LogChannelType.Join to 0x000000, LogChannelType.Leave to 0xFFFFFF).forEach { (event, rgb) ->
            val embed = DiscordEventEmbeds.render(
                MessageFormat.parse("Hello"), config.embedColorFor(event, Color.GREEN), false,
            ).single()
            assertEquals(rgb, embed.toData().getInt("color"))
        }
    }

    @Test
    fun `server notifications preserve formatted templates and event colors without a player header`() {
        listOf(
            Color.GREEN to "<bold>Started</bold>: {count}/{max}",
            Color.RED to "<bold>Stopped</bold>: {count}/{max}",
        ).forEach { (color, template) ->
            val message = MessageFormat.render(template, mapOf("count" to 3, "max" to 20))
            val embed = DiscordEventEmbeds.render(message, color, ansiColors = false).single()

            val event = if (color == Color.GREEN) "Started" else "Stopped"
            assertEquals("**$event**: 3/20", embed.description)
            assertEquals(color, embed.color)
            assertNull(embed.author)
        }
    }

    @Test
    fun `server embeds honor the Discord ANSI color option`() {
        val message = MessageFormat.parse("<red><bold>Stopped</bold></red>")
        val markdown = DiscordEventEmbeds.render(message, Color.RED, ansiColors = false).single()
        val ansi = DiscordEventEmbeds.render(message, Color.RED, ansiColors = true).single()

        assertEquals("**Stopped**", markdown.description)
        assertEquals("```ansi\n\u001B[0;1;31mStopped\u001B[0m\n```", ansi.description)
        assertEquals(Color.RED, ansi.color)
    }

    @Test
    fun `long server templates are split at the embed description limit`() {
        val content = "a".repeat(5000)
        val embeds = DiscordEventEmbeds.render(MessageFormat.parse("<green>$content</green>"), Color.GREEN, true)

        assertEquals(2, embeds.size)
        assertTrue(embeds.all { it.description!!.length <= 4096 && it.color == Color.GREEN })
        assertEquals(content, embeds.joinToString("") { MessageFormat.parse(it.description!!).plainText })
    }

    @Test
    fun `empty formatted messages do not produce notifications`() {
        assertTrue(DiscordEventEmbeds.render(MessageFormat.parse("<red></red>"), Color.RED, true).isEmpty())
    }

    @Test
    fun `event embed descriptions are sanitized before sending`() {
        val embeds = DiscordEventEmbeds.render(
            MessageFormat.parse("Stopped <@123>"),
            Color.RED,
            ansiColors = false,
            sanitize = { it.replace("<@123>", "@\u200Buser") },
        )

        assertEquals("Stopped @\u200Buser", embeds.single().description)
    }

    @Test
    fun `player events retain their name avatar and color`() {
        val player = MinecraftPlayerRef(UUID.fromString("00000000-0000-0000-0000-000000000001"), "Alex")
        val embed = DiscordEventEmbeds.render(MessageFormat.parse("Alex joined"), Color.GREEN, false, player).single()

        assertEquals("Alex joined", embed.description)
        assertEquals(Color.GREEN, embed.color)
        assertEquals("Alex", embed.author?.name)
        assertEquals("https://visage.surgeplay.com/face/256/${player.uuid}", embed.author?.iconUrl)
    }
}
