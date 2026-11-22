package net.ririfa.fabricord.discord

import net.dv8tion.jda.api.EmbedBuilder
import net.dv8tion.jda.api.entities.MessageEmbed
import net.ririfa.fabricord.util.DiscordTextRenderer
import net.ririfa.fabricord.util.FormattedText
import java.awt.Color

internal object DiscordEventEmbeds {
    fun render(
        message: FormattedText,
        color: Color,
        ansiColors: Boolean,
        player: MinecraftPlayerRef? = null,
        sanitize: (String) -> String = { it },
    ): List<MessageEmbed> = DiscordTextRenderer.chunks(message, ansiColors, 4096).map { content ->
        val builder = EmbedBuilder()
            .setColor(color)
            .setDescription(sanitize(content))
        player?.let {
            builder.setAuthor(it.name, null, "https://visage.surgeplay.com/face/256/${it.uuid}")
        }
        builder.build()
    }
}
