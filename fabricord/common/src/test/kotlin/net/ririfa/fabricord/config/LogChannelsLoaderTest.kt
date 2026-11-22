package net.ririfa.fabricord.config

import org.yaml.snakeyaml.Yaml
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class LogChannelsLoaderTest {
    @Test
    fun `loads documented server event keys from YAML`() {
        val yaml = """
            LogChannels:
              DEFAULT: ["100"]
              CHAT: ["100"]
              SERVER_START: ["200"]
              SERVER_STOP: ["300"]
        """.trimIndent()
        val raw = Yaml().load<Map<String, Any>>(yaml)
        val loaded = LogChannelsLoader().load(raw["LogChannels"])

        assertEquals(setOf("200"), loaded?.get(LogChannelType.ServerStart))
        assertEquals(setOf("300"), loaded?.get(LogChannelType.ServerStop))
        assertEquals(setOf("100"), loaded?.get(LogChannelType.Default))
    }

    @Test
    fun `event-specific destinations override DEFAULT for every event`() {
        val raw = mapOf(
            "DEFAULT" to listOf("100"),
            "CHAT" to listOf("200", "201"),
            "ADVANCEMENT" to listOf("200", "201"),
            "DEATH" to listOf("200", "201"),
            "JOIN" to listOf("200", "201"),
            "LEAVE" to listOf("200", "201"),
            "SERVER_START" to listOf("200", "201"),
            "SERVER_STOP" to listOf("200", "201"),
        )
        val config = FConfig(logChannels = LogChannelsLoader().load(raw))
        LogChannelType.entries.filter { it != LogChannelType.Default }.forEach { event ->
            assertEquals(setOf("200", "201"), config.channelsFor(event), "$event must not include DEFAULT")
        }
    }

    @Test
    fun `camel case and case-insensitive event names remain supported`() {
        listOf("SERVER_START", "server_start", "ServerStart", "SERVERSTART").forEach { key ->
            val loaded = LogChannelsLoader().load(mapOf(key to listOf("200")))
            assertEquals(setOf("200"), loaded?.get(LogChannelType.ServerStart), key)
        }
        listOf("SERVER_STOP", "server_stop", "ServerStop", "SERVERSTOP").forEach { key ->
            val loaded = LogChannelsLoader().load(mapOf(key to listOf("300")))
            assertEquals(setOf("300"), loaded?.get(LogChannelType.ServerStop), key)
        }
    }

    @Test
    fun `missing and blank destinations fall back to DEFAULT`() {
        val config = FConfig(logChannels = LogChannelsLoader().load(mapOf(
            "DEFAULT" to listOf("100"),
            "SERVER_START" to emptyList<String>(),
            "SERVER_STOP" to listOf(""),
        )))
        assertEquals(setOf("100"), config.channelsFor(LogChannelType.ServerStart))
        assertEquals(setOf("100"), config.channelsFor(LogChannelType.ServerStop))
        assertEquals(setOf("100"), config.channelsFor(LogChannelType.Chat))
    }

    @Test
    fun `no default or specific destination disables the event`() {
        assertNull(FConfig().channelsFor(LogChannelType.ServerStart))
        val config = FConfig(logChannels = LogChannelsLoader().load(mapOf(
            "DEFAULT" to listOf(""),
            "SERVER_START" to emptyList<String>(),
            "CHAT" to listOf("200"),
        )))
        assertNull(config.channelsFor(LogChannelType.ServerStart))
        assertEquals(setOf("200"), config.channelsFor(LogChannelType.Chat))
    }

    @Test
    fun `config file loading routes server events exclusively to their own channels`() {
        val directory = Files.createTempDirectory("fabricord-channel-config-test")
        try {
            Files.writeString(directory.resolve("config.yml"), """
                version: "2.2.0"
                LogChannels:
                  DEFAULT: ["100"]
                  CHAT: ["100"]
                  SERVER_START: ["200"]
                  SERVER_STOP: ["300"]
            """.trimIndent())
            val manager = ConfigManager(directory)
            val config = manager.config
            assertFalse(manager.isErrorOccurred)
            assertEquals(setOf("200"), config.channelsFor(LogChannelType.ServerStart))
            assertEquals(setOf("300"), config.channelsFor(LogChannelType.ServerStop))
            assertEquals(setOf("100"), config.channelsFor(LogChannelType.Chat))
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
