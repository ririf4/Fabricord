package net.ririfa.fabricord.config

import net.ririfa.fabricord.util.MessageFormat
import net.ririfa.fabricord.util.TextColor
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FormattingConfigTest {
    @Test
    fun `configured Discord username colors survive updates and reloads and render in Minecraft`() {
        val directory = Files.createTempDirectory("fabricord-username-color-config-test")
        try {
            val format = "[Discord{role_prefix}] <gold>{user}</gold> » {message}"
            Files.writeString(directory.resolve("config.yml"), """
                version: "2.1.0"
                DiscordToMinecraftMessageFormat: "$format"
            """.trimIndent())
            val manager = ConfigManager(directory)
            assertEquals(format, manager.config.discordToMinecraftMessageFormat)
            assertFalse(manager.isErrorOccurred)
            assertTrue(manager.reload())
            val configured = manager.config.discordToMinecraftMessageFormat
            assertEquals(format, configured)
            val text = MessageFormat.render(
                requireNotNull(configured),
                mapOf("user" to "Alex", "role_prefix" to "", "message" to "Hello"),
                minecraftChat = true,
            )
            assertEquals("[Discord] Alex » Hello", text.plainText)
            assertEquals(TextColor.GOLD, text.spans.first { "Alex" in it.text }.style.color)
            assertEquals(TextColor.WHITE, text.spans.last().style.color)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun `config update adds the Discord color option without enabling disabled notifications`() {
        val directory = Files.createTempDirectory("fabricord-formatting-config-test")
        try {
            val template = javaClass.getResourceAsStream("/assets/fabricord/config/languages/en.yml")!!
                .bufferedReader().use { it.readText() }
            val messageKeys = listOf("ServerStartMessage", "ServerStopMessage", "PlayerJoinMessage", "PlayerLeaveMessage")
            var existing = template.replace("version: \"2.4.0\"", "version: \"2.1.0\"")
                .replace("UseAnsiColorsInDiscord: false", "")
            messageKeys.forEach { key -> existing = existing.replace(Regex("(?m)^$key:.*$"), "$key: \"\"") }
            val path = directory.resolve("config.yml")
            Files.writeString(path, existing)
            val manager = ConfigManager(directory)
            val config = manager.config
            assertFalse(manager.isErrorOccurred)
            assertFalse(config.useAnsiColorsInDiscord)
            assertNull(config.serverStartMessage)
            assertNull(config.serverStopMessage)
            assertNull(config.playerJoinMessage)
            assertNull(config.playerLeaveMessage)
            val updated = Files.readString(path)
            assertTrue(updated.contains("UseAnsiColorsInDiscord: false"))
            assertTrue(updated.contains("2.4.0"))
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun `Discord ANSI colors can be explicitly enabled`() {
        val directory = Files.createTempDirectory("fabricord-formatting-config-test")
        try {
            val template = javaClass.getResourceAsStream("/assets/fabricord/config/languages/en.yml")!!
                .bufferedReader().use { it.readText() }
            Files.writeString(directory.resolve("config.yml"), template.replace("UseAnsiColorsInDiscord: false", "UseAnsiColorsInDiscord: true"))
            val manager = ConfigManager(directory)
            assertTrue(manager.config.useAnsiColorsInDiscord)
            assertFalse(manager.isErrorOccurred)
            assertEquals("{player} joined the server", manager.config.playerJoinMessage)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
