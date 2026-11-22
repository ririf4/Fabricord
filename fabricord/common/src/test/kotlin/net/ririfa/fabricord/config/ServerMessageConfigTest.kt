package net.ririfa.fabricord.config

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServerMessageConfigTest {
    @Test
    fun `server embeds default to disabled`() {
        assertFalse(FConfig().useEmbedsForServerMessages)
        listOf("en", "ja").forEach { language ->
            val template = javaClass.getResourceAsStream("/assets/fabricord/config/languages/$language.yml")!!
                .use { FabricordYamlParser().parse(it) }
            assertEquals(false, template["UseEmbedsForServerMessages"])
        }
    }

    @Test
    fun `config update adds the embed option without re-enabling blank server notifications or changing routes`() {
        val directory = Files.createTempDirectory("fabricord-server-message-update-test")
        try {
            val path = directory.resolve("config.yml")
            Files.writeString(path, """
                version: "2.2.0"
                ServerStartMessage: ""
                ServerStopMessage: ""
                LogChannels:
                  DEFAULT: ["100"]
                  SERVER_START: ["200"]
                  SERVER_STOP: ["300"]
            """.trimIndent())
            val manager = ConfigManager(directory)
            val config = manager.config

            assertFalse(manager.isErrorOccurred)
            assertFalse(config.useEmbedsForServerMessages)
            assertNull(config.serverStartMessage)
            assertNull(config.serverStopMessage)
            assertEquals(setOf("200"), config.channelsFor(LogChannelType.ServerStart))
            assertEquals(setOf("300"), config.channelsFor(LogChannelType.ServerStop))
            val updated = Files.readString(path).byteInputStream().use { FabricordYamlParser().parse(it) }
            assertEquals("2.4.0", updated["version"])
            assertEquals(false, updated["UseEmbedsForServerMessages"])
            assertTrue(manager.reload())
            assertNull(manager.config.serverStartMessage)
            assertNull(manager.config.serverStopMessage)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun `explicit embed selection and server templates survive update and reload`() {
        val directory = Files.createTempDirectory("fabricord-server-message-config-test")
        try {
            val start = "<green><bold>Started {count}/{max}</bold></green>"
            val stop = "<red>Stopped after {uptime}</red>"
            Files.writeString(directory.resolve("config.yml"), """
                version: "2.2.0"
                UseEmbedsForServerMessages: true
                ServerStartMessage: "$start"
                ServerStopMessage: "$stop"
            """.trimIndent())
            val manager = ConfigManager(directory)
            assertTrue(manager.config.useEmbedsForServerMessages)
            assertFalse(manager.isErrorOccurred)
            assertEquals(start, manager.config.serverStartMessage)
            assertEquals(stop, manager.config.serverStopMessage)
            assertTrue(manager.reload())
            assertTrue(manager.config.useEmbedsForServerMessages)
            assertEquals(start, manager.config.serverStartMessage)
            assertEquals(stop, manager.config.serverStopMessage)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
