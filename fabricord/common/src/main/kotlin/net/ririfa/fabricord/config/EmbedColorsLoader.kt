package net.ririfa.fabricord.config

import net.ririfa.yacla.loader.FieldLoader
import java.awt.Color

class EmbedColorsLoader : FieldLoader {
    private val hexColor = Regex("#[0-9a-fA-F]{6}")

    override fun load(raw: Any?): Map<LogChannelType, Color>? {
        val colors = raw as? Map<*, *> ?: return null
        return colors.mapNotNull { (key, value) ->
            val name = (key as? String)?.trim()?.replace("_", "") ?: return@mapNotNull null
            val type = LogChannelType.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
                ?.takeUnless { it == LogChannelType.Default || it == LogChannelType.Chat }
                ?: return@mapNotNull null
            val hex = (value as? String)?.trim()?.takeIf(hexColor::matches) ?: return@mapNotNull null
            type to Color(hex.substring(1).toInt(16))
        }.toMap().takeIf { it.isNotEmpty() }
    }
}
