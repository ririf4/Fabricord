package net.ririfa.fabricord.config

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiscordCommandPermissionsLoaderTest {
    @Test
    fun `loads permission maps case insensitively`() {
        val loaded = DiscordCommandPermissionsLoader().load(
            mapOf(
                "Run" to mapOf(
                    "mode" to "linked_operator_or_allow_list",
                    "allowedRoleIds" to listOf("10", "20"),
                    "AllowedUserIDs" to listOf("30"),
                )
            )
        )

        assertEquals(
            DiscordCommandPermission(
                mode = DiscordCommandPermissionMode.LINKED_OPERATOR_OR_ALLOW_LIST,
                allowedRoleIDs = setOf("10", "20"),
                allowedUserIDs = setOf("30"),
            ),
            loaded?.get("run"),
        )
    }

    @Test
    fun `loads single and grouped arbitrary command names from YAML`() {
        val raw = FabricordYamlParser().parse("""
            DiscordCommandPermissions:
              "say":
                Mode: "EVERYONE"
              [" Time ", "/Weather", "mod:custom"]:
                Mode: "ALLOW_LIST"
                AllowedRoleIDs: ["10"]
                AllowedUserIDs: ["20"]
        """.trimIndent().byteInputStream())
        val loaded = DiscordCommandPermissionsLoader().load(raw["DiscordCommandPermissions"])

        assertEquals(DiscordCommandPermission(DiscordCommandPermissionMode.EVERYONE), loaded?.get("say"))
        val grouped = DiscordCommandPermission(
            mode = DiscordCommandPermissionMode.ALLOW_LIST,
            allowedRoleIDs = setOf("10"),
            allowedUserIDs = setOf("20"),
        )
        listOf("time", "weather", "mod:custom").forEach { command ->
            assertEquals(grouped, loaded?.get(command), command)
        }
        assertEquals(4, loaded?.size)
    }

    @Test
    fun `ignores empty and non-string command names`() {
        val permission = mapOf("Mode" to "DISABLED")
        val loaded = DiscordCommandPermissionsLoader().load(mapOf(
            "" to permission,
            " / " to permission,
            123 to permission,
            emptyList<String>() to permission,
            listOf("", null, 123, "stop") to permission,
            "say" to "EVERYONE",
        ))

        assertEquals(mapOf("stop" to DiscordCommandPermission(DiscordCommandPermissionMode.DISABLED)), loaded)
        assertNull(DiscordCommandPermissionsLoader().load(emptyMap<String, Any>()))
    }

    @Test
    fun `later entries override earlier grouped rules`() {
        val loaded = DiscordCommandPermissionsLoader().load(linkedMapOf(
            listOf("say", "weather") to mapOf("Mode" to "EVERYONE"),
            "WEATHER" to mapOf("Mode" to "DISABLED"),
        ))

        assertEquals(DiscordCommandPermissionMode.EVERYONE, loaded?.get("say")?.mode)
        assertEquals(DiscordCommandPermissionMode.DISABLED, loaded?.get("weather")?.mode)
    }

    @Test
    fun `config loading and reload preserve grouped command keys`() {
        val directory = Files.createTempDirectory("fabricord-command-permissions-test")
        try {
            val path = directory.resolve("config.yml")
            Files.writeString(path, """
                version: "2.2.0"
                DiscordCommandPermissions:
                  "say":
                    Mode: "EVERYONE"
                  ["time", "weather"]:
                    Mode: "ALLOW_LIST"
                    AllowedRoleIDs: ["10"]
            """.trimIndent())
            val manager = ConfigManager(directory)
            assertEquals(DiscordCommandPermissionMode.EVERYONE, manager.config.commandPermission("say").mode)
            assertFalse(manager.isErrorOccurred)
            listOf("time", "weather").forEach { command ->
                assertEquals(setOf("10"), manager.config.commandPermission(command).allowedRoleIDs)
            }
            assertTrue(manager.reload())
            assertFalse(manager.isErrorOccurred)
            assertEquals(setOf("10"), manager.config.commandPermission("weather").allowedRoleIDs)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun `config updates preserve arbitrary and grouped permissions without inserting conflicting defaults`() {
        val directory = Files.createTempDirectory("fabricord-command-permissions-update-test")
        try {
            val path = directory.resolve("config.yml")
            Files.writeString(path, """
                version: "2.1.0"
                DiscordCommandPermissions:
                  ["kick", "ban", "say"]:
                    Mode: "ALLOW_LIST"
                    AllowedUserIDs: ["20"]
                  "say":
                    Mode: "DISABLED"
            """.trimIndent())
            val manager = ConfigManager(directory)
            val config = manager.config
            assertFalse(manager.isErrorOccurred)
            listOf("kick", "ban").forEach { command ->
                assertEquals(DiscordCommandPermissionMode.ALLOW_LIST, config.commandPermission(command).mode)
                assertEquals(setOf("20"), config.commandPermission(command).allowedUserIDs)
            }
            assertEquals(DiscordCommandPermissionMode.DISABLED, config.commandPermission("say").mode)
            assertTrue(Files.readString(path).contains("2.4.0"))
            assertTrue(manager.reload())
            assertEquals(config.discordCommandPermissions, manager.config.discordCommandPermissions)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
