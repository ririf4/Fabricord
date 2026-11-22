package net.ririfa.fabricord.config

import net.ririfa.yacla.loader.UpdateStrategy
import net.ririfa.yacla.loader.UpdateStrategyRegistry
import net.ririfa.yacla.loader.util.UpdateContext
import net.ririfa.yacla.loader.util.isOlderVersion
import net.ririfa.yacla.parser.ConfigParser
import net.ririfa.yacla.yaml.YamlParser
import org.snakeyaml.engine.v2.api.Dump
import org.snakeyaml.engine.v2.api.DumpSettings
import org.snakeyaml.engine.v2.api.Load
import org.snakeyaml.engine.v2.api.LoadSettings
import org.snakeyaml.engine.v2.api.StreamDataWriter
import org.snakeyaml.engine.v2.composer.Composer
import org.snakeyaml.engine.v2.nodes.MappingNode
import org.snakeyaml.engine.v2.nodes.NodeTuple
import org.snakeyaml.engine.v2.nodes.ScalarNode
import org.snakeyaml.engine.v2.parser.ParserImpl
import org.snakeyaml.engine.v2.scanner.StreamReader
import java.io.InputStream
import java.io.StringWriter
import java.nio.file.Files

internal class FabricordYamlParser : ConfigParser by YamlParser() {
    init {
        UpdateStrategyRegistry.register(FabricordYamlParser::class.java, FabricordYamlUpdateStrategy())
    }

    override fun parse(input: InputStream): Map<String, Any> {
        val settings = LoadSettings.builder().setAllowNonScalarKeys(true).build()
        val parsed = Load(settings).loadFromInputStream(input)
        @Suppress("UNCHECKED_CAST")
        return parsed as? Map<String, Any> ?: error("Expected a YAML configuration mapping")
    }
}

private class FabricordYamlUpdateStrategy : UpdateStrategy {
    private val settings = LoadSettings.builder()
        .setAllowNonScalarKeys(true)
        .setParseComments(true)
        .build()

    override fun updateIfNeeded(context: UpdateContext): Boolean {
        val defaults = javaClass.getResourceAsStream(context.resourcePath)
            ?.use(::readMapping) ?: error("Default config not found: ${context.resourcePath}")
        val current = Files.newInputStream(context.targetFile).use(::readMapping)
        val defaultVersion = defaults.version()
        val currentVersion = current.version()
        if (!isOlderVersion(currentVersion, defaultVersion)) return false

        context.logger?.info("Updating config from version $currentVersion to $defaultVersion")
        merge(defaults, current)
        val writer = YamlStringWriter()
        Dump(DumpSettings.builder().setDumpComments(true).build()).dumpNode(defaults, writer)
        Files.writeString(context.targetFile, writer.toString())
        return true
    }

    private fun readMapping(input: InputStream): MappingNode = input.bufferedReader().use { reader ->
        val parser = ParserImpl(settings, StreamReader(settings, reader))
        Composer(settings, parser).singleNode.orElse(null) as? MappingNode
            ?: error("Expected a YAML configuration mapping")
    }

    private fun MappingNode.version(): String = value
        .firstOrNull { (it.keyNode as? ScalarNode)?.value.equals("version", ignoreCase = true) }
        ?.valueNode.let { (it as? ScalarNode)?.value } ?: "1.0.0"

    private fun merge(defaults: MappingNode, current: MappingNode) {
        val merged = defaults.value.map { default ->
            val name = (default.keyNode as? ScalarNode)?.value
            if (name.equals("version", ignoreCase = true)) return@map default
            val existing = current.value.firstOrNull {
                (it.keyNode as? ScalarNode)?.value.equals(name, ignoreCase = true)
            } ?: return@map default
            val defaultValue = default.valueNode
            val currentValue = existing.valueNode
            // Preserve custom command groups, event key aliases, and their ordering instead
            // of replacing them with the template's individual entries.
            if (name.equals("DiscordCommandPermissions", ignoreCase = true) ||
                name.equals("EmbedColors", ignoreCase = true) ||
                name.equals("LogChannels", ignoreCase = true)
            ) {
                NodeTuple(default.keyNode, currentValue)
            } else if (defaultValue is MappingNode && currentValue is MappingNode) {
                merge(defaultValue, currentValue)
                default
            } else {
                NodeTuple(default.keyNode, currentValue)
            }
        }
        defaults.value.clear()
        defaults.value.addAll(merged)
    }
}

private class YamlStringWriter : StringWriter(), StreamDataWriter {
    override fun write(str: String) = super.write(str)
    override fun write(str: String, off: Int, len: Int) = super.write(str, off, len)
    override fun flush() = super<StringWriter>.flush()
}
