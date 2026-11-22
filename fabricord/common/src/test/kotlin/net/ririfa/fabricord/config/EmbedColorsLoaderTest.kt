package net.ririfa.fabricord.config

import java.awt.Color
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EmbedColorsLoaderTest {
    @Test
    fun `loads RGB colors for every notification with case insensitive event names`() {
        val loaded = EmbedColorsLoader().load(mapOf(
            "SERVER_START" to "#123456",
            "server_stop" to " #aBcD09 ",
            " Join " to "#000000",
            "LEAVE" to "#FFFFFF",
            "death" to "#2B2D31",
            "Advancement" to "#FEE75C",
        ))

        assertEquals(mapOf(
            LogChannelType.ServerStart to Color(0x123456),
            LogChannelType.ServerStop to Color(0xABCD09),
            LogChannelType.Join to Color.BLACK,
            LogChannelType.Leave to Color.WHITE,
            LogChannelType.Death to Color(0x2B2D31),
            LogChannelType.Advancement to Color(0xFEE75C),
        ), loaded)
    }

    @Test
    fun `blank and malformed colors use the existing event color`() {
        val invalid = listOf("", "  ", "#fff", "#12345678", "#12345g", "123456", "red", 123, null, listOf("#123456"))
        invalid.forEach { value ->
            val config = FConfig(embedColors = EmbedColorsLoader().load(mapOf("JOIN" to value)))
            assertEquals(Color.GREEN, config.embedColorFor(LogChannelType.Join, Color.GREEN), "$value")
        }
        assertNull(EmbedColorsLoader().load(null))
        assertNull(EmbedColorsLoader().load("#123456"))
    }

    @Test
    fun `non-notification keys are ignored without losing valid colors`() {
        val loaded = EmbedColorsLoader().load(mapOf(
            "DEFAULT" to "#123456",
            "CHAT" to "#123456",
            "unknown" to "#123456",
            123 to "#123456",
            "JOIN" to "#654321",
        ))

        assertEquals(mapOf(LogChannelType.Join to Color(0x654321)), loaded)
    }

    @Test
    fun `later aliases override earlier colors for the same event`() {
        val loaded = EmbedColorsLoader().load(linkedMapOf(
            "SERVER_START" to "#123456",
            "ServerStart" to "#654321",
        ))

        assertEquals(mapOf(LogChannelType.ServerStart to Color(0x654321)), loaded)
    }

    @Test
    fun `color overrides only affect the configured notification`() {
        val config = FConfig(embedColors = mapOf(LogChannelType.Join to Color(0x123456)))

        assertEquals(Color(0x123456), config.embedColorFor(LogChannelType.Join, Color.GREEN))
        assertEquals(Color.RED, config.embedColorFor(LogChannelType.Leave, Color.RED))
        assertEquals(Color.GREEN, config.embedColorFor(LogChannelType.ServerStart, Color.GREEN))
    }

    @Test
    fun `bundled defaults retain the existing border colors`() {
        listOf("en", "ja").forEach { language ->
            val template = javaClass.getResourceAsStream("/assets/fabricord/config/languages/$language.yml")!!
                .use { FabricordYamlParser().parse(it) }
            val loaded = EmbedColorsLoader().load(template["EmbedColors"])
            assertNull(loaded)
            val config = FConfig(embedColors = loaded)
            mapOf(
                LogChannelType.ServerStart to Color.GREEN,
                LogChannelType.ServerStop to Color.RED,
                LogChannelType.Join to Color.GREEN,
                LogChannelType.Leave to Color.RED,
                LogChannelType.Death to Color(0x2B2D31),
                LogChannelType.Advancement to Color(0xFEE75C),
            ).forEach { (event, color) -> assertEquals(color, config.embedColorFor(event, color)) }
        }
    }

    @Test
    fun `configuration updates preserve event aliases colors templates and destinations and allow resetting a color`() {
        val directory = Files.createTempDirectory("fabricord-embed-color-config-test")
        try {
            val path = directory.resolve("config.yml")
            val original = """
                version: "2.3.0"
                UseEmbedsForServerMessages: true
                ServerStartMessage: "<bold>Online {count}</bold>"
                ServerStopMessage: ""
                LogChannels:
                  DEFAULT: ["100"]
                  ServerStart: ["200"]
                EmbedColors:
                  ServerStart: "#123456"
                  server_stop: "#ABCDEF"
            """.trimIndent()
            Files.writeString(path, original)
            val manager = ConfigManager(directory)
            val config = manager.config

            assertFalse(manager.isErrorOccurred)
            assertTrue(config.useEmbedsForServerMessages)
            assertEquals("<bold>Online {count}</bold>", config.serverStartMessage)
            assertNull(config.serverStopMessage)
            assertEquals(Color(0x123456), config.embedColorFor(LogChannelType.ServerStart, Color.GREEN))
            assertEquals(Color(0xABCDEF), config.embedColorFor(LogChannelType.ServerStop, Color.RED))
            assertEquals(setOf("200"), config.channelsFor(LogChannelType.ServerStart))
            assertEquals(setOf("100"), config.channelsFor(LogChannelType.ServerStop))
            val updatedText = Files.readString(path)
            val updated = updatedText.byteInputStream().use { FabricordYamlParser().parse(it) }
            val previous = original.byteInputStream().use { FabricordYamlParser().parse(it) }
            assertEquals("2.4.0", updated["version"])
            assertEquals(previous["EmbedColors"], updated["EmbedColors"])
            assertEquals(previous["LogChannels"], updated["LogChannels"])
            assertTrue(manager.reload())
            assertEquals(config.embedColors, manager.config.embedColors)

            Files.writeString(path, updatedText.replace("#123456", ""))
            assertTrue(manager.reload())
            assertEquals(Color.GREEN, manager.config.embedColorFor(LogChannelType.ServerStart, Color.GREEN))
            assertEquals(Color(0xABCDEF), manager.config.embedColorFor(LogChannelType.ServerStop, Color.RED))
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
