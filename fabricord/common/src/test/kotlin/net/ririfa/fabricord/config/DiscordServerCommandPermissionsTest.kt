package net.ririfa.fabricord.config

import net.ririfa.fabricord.discord.DiscordCommandAuthorizer
import net.ririfa.fabricord.discord.DiscordMemberIdentity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DiscordServerCommandPermissionsTest {
    private val member = DiscordMemberIdentity("100", setOf("200"))
    private val allowListed = DiscordCommandPermission(
        mode = DiscordCommandPermissionMode.ALLOW_LIST,
        allowedRoleIDs = setOf("200"),
    )
    private val disabled = DiscordCommandPermission(DiscordCommandPermissionMode.DISABLED)
    private val everyone = DiscordCommandPermission(DiscordCommandPermissionMode.EVERYONE)

    @Test
    fun `explicit server command rules override run and console requirements`() {
        val config = FConfig(discordCommandPermissions = mapOf(
            "say" to allowListed,
            "stop" to disabled,
            "kick" to disabled,
        ))

        listOf("run", "console").forEach { route ->
            assertTrue(authorized(config, "say Hello world", route, linkedOperator = false))
            assertFalse(authorized(config, "stop", route, linkedOperator = true))
            assertFalse(authorized(config, "kick Steve", route, linkedOperator = true))
        }
        assertEquals(disabled, config.serverCommandPermission("kick Steve", "kick"))
    }

    @Test
    fun `commands without a rule retain the route permission and linked operator default`() {
        val config = FConfig(discordCommandPermissions = mapOf(
            "run" to everyone,
            "console" to disabled,
        ))

        assertTrue(authorized(config, "list", "run", linkedOperator = false))
        assertFalse(authorized(config, "list", "console", linkedOperator = true))
        assertFalse(authorized(FConfig(), "list", "run", linkedOperator = false))
        assertTrue(authorized(FConfig(), "list", "run", linkedOperator = true))
    }

    @Test
    fun `matching ignores slash case and arguments and uses exact command names`() {
        val config = FConfig(discordCommandPermissions = mapOf("say" to everyone))

        listOf("say hello", " /SAY hello ", "say\thello").forEach { command ->
            assertEquals(everyone, config.serverCommandPermission(command, "run"), command)
        }
        assertEquals(DiscordCommandPermission(), config.serverCommandPermission("sayhello", "run"))
        assertEquals(DiscordCommandPermission(), config.serverCommandPermission("list say", "run"))
        assertEquals(DiscordCommandPermission(), config.serverCommandPermission(" ", "run"))
    }

    @Test
    fun `namespaced commands use explicit namespaced rules then unqualified rules`() {
        val config = FConfig(discordCommandPermissions = mapOf(
            "say" to everyone,
            "minecraft:say" to disabled,
            "stop" to disabled,
            "mod:custom" to allowListed,
        ))

        assertEquals(disabled, config.serverCommandPermission("/MINECRAFT:say hello", "run"))
        assertEquals(everyone, config.serverCommandPermission("mod:say hello", "console"))
        assertEquals(disabled, config.serverCommandPermission("minecraft:stop", "run"))
        assertEquals(allowListed, config.serverCommandPermission("mod:custom arg", "run"))
    }

    private fun authorized(config: FConfig, command: String, route: String, linkedOperator: Boolean): Boolean =
        DiscordCommandAuthorizer.isAuthorized(config.serverCommandPermission(command, route), member, linkedOperator)
}
