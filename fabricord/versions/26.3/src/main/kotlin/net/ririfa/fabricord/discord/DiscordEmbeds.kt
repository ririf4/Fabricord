package net.ririfa.fabricord.discord

import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.ririfa.fabricord.Fabricord
import net.ririfa.fabricord.config.LogChannelType
import net.ririfa.fabricord.util.FormattedText
import net.ririfa.fabricord.util.MessageFormat
import net.ririfa.fabricord.util.MessageTemplate
import java.awt.Color

object DiscordEmbeds {
    @JvmStatic
    fun sendJoin(player: ServerPlayer) {
        val message = Fabricord.config.playerJoinMessage
            ?.let { MessageFormat.render(it, playerValues(player)) }
            ?: return
        sendPlayerEmbed(player, message, Color.GREEN, LogChannelType.Join)
    }

    @JvmStatic
    fun sendLeave(player: ServerPlayer) {
        val message = Fabricord.config.playerLeaveMessage
            ?.let { MessageFormat.render(it, playerValues(player)) }
            ?: return
        sendPlayerEmbed(player, message, Color.RED, LogChannelType.Leave)
    }

    @JvmStatic
    fun sendDeath(player: ServerPlayer, message: Component) {
        val rendered = MessageFormat.render(
            Fabricord.config.playerDeathMessage ?: "{message}",
            playerValues(player) + ("message" to message.string),
        )
        sendPlayerEmbed(player, rendered, Color(0x2B2D31), LogChannelType.Death)
    }

    @JvmStatic
    fun sendAdvancement(player: ServerPlayer, title: String) {
        val message = MessageFormat.render(
            Fabricord.config.playerAdvancementMessage ?: "{player} has made the advancement {advancement}",
            playerValues(player) + ("advancement" to title),
        )
        sendPlayerEmbed(
            player,
            message,
            Color(0xFEE75C),
            LogChannelType.Advancement,
        )
    }

    private fun playerValues(player: ServerPlayer): Map<String, Any> =
        MessageTemplate.serverValues(DiscordBridge.platform.snapshot()) + mapOf(
            "player" to player.name.string,
            "uuid" to player.uuid,
        )

    private fun sendPlayerEmbed(
        player: ServerPlayer,
        message: FormattedText,
        color: Color,
        channelType: LogChannelType,
    ) {
        DiscordBridge.sendPlayerEvent(player.uuid, player.name.string, message, color, channelType)
    }
}
