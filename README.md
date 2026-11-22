# Fabricord

Fabricord is a server-side Fabric mod that connects Minecraft server chat and events to Discord.
It is intended as a Fabric alternative to DiscordSRV and does not need to be installed on clients.

> Fabricord is not affiliated with the mod of the same name published on CurseForge.

## Features

- Bidirectional chat between Minecraft and Discord
- Join, leave, death, and advancement notifications
- Minecraft and Discord account linking, lookup, and unlinking
- Discord mentions associated with linked accounts
- Discord slash commands for server information and administration
- Per-command Discord user and role permissions
- Discord role to Minecraft operator synchronization
- Optional Minecraft console relay
- Configurable message templates with server and event placeholders
- English, Japanese, German, and French messages

## Supported versions

The repository currently contains compatibility modules for:

- 26.3
- 26.1-26.1.2
- 1.21.9-1.21.11, 1.21.6-1.21.8, and 1.20.5-1.21.5
- 1.20.3-1.20.4, 1.20.2, and 1.20-1.20.1
- 1.19.3-1.19.4, 1.19.1-1.19.2, and 1.19
- 1.18-1.18.2
- 1.17-1.17.1
- 1.16.4-1.16.5
- 1.16.1-1.16.3
- 1.16
- 1.15-1.15.2
- 1.14.4, 1.14.3, and 1.14-1.14.2

Modules are organized around Minecraft API compatibility boundaries. Each module combines its version-specific sources with the shared sources in `fabricord/common`.

Fabricord bundles SQLite native libraries for 64-bit Windows, Linux (glibc and
musl), and macOS on x86_64 and ARM64. Other operating systems and architectures
are not supported.

## Installation

1. Install Fabric Loader and Fabric API for the target Minecraft version.
2. Place the matching Fabricord JAR in the server's `mods` directory.
3. Start the server once to generate `fabricord/config.yml`.
4. Configure `botToken`, `logChannels`, and any optional integrations.
5. Restart the server.

Discord application setup:

- [English guide](docs/BOT_INSTALL_EN.md)
- [Japanese guide](docs/BOT_INSTALL_JA.md)

## Message formatting

Chat and event templates support shared color/decorations such as
`<red><bold>{message}</bold></red>` and ANSI generator output.
`UseAnsiColorsInDiscord: false` keeps Discord's normal Markdown presentation
while retaining colors in Minecraft; enable it for ANSI-colored Discord chat
and event embed descriptions. See the [formatting guide](docs/MESSAGE_FORMAT.md)
for supported tags, placeholders, examples and display limitations.
A [Japanese guide](docs/MESSAGE_FORMAT_JA.md) is also available.

## Command permissions

`DiscordCommandPermissions` accepts a command name or a YAML list of command names
as each key. For example:

```yaml
DiscordCommandPermissions:
  "say":
    Mode: "ALLOW_LIST"
    AllowedUserIDs: ["123456789012345678"]
  ["time", "weather"]:
    Mode: "ALLOW_LIST"
    AllowedRoleIDs: ["123456789012345678"]
  run:
    Mode: "LINKED_OPERATOR"
  console:
    Mode: "LINKED_OPERATOR"
```

Minecraft commands executed through `/run` or the console channel use their own
rule when configured, otherwise the `run` or `console` rule. In this example,
the listed user can run `say` and the listed role can run `time` and `weather`
without a linked operator account. Other commands still require a linked operator.
The existing `kick`, `ban`, `pardon`, and `accounts` rules remain supported.

Matching uses the command name before its arguments, ignoring case and an optional
leading slash. Namespaced commands such as `minecraft:say` use an exact rule first,
then the unqualified `say` rule. Aliases need their own entries; group them in a list
to share a rule. If entries overlap, the last entry wins. Rules cover the command
being invoked; they do not inspect nested commands passed to `execute` or functions.

## Building

Build and test every compatibility module with:

```shell
./gradlew build
```

To build and test only one compatibility module, use its task path:

```shell
./gradlew :26.3:build
```

Configuration on demand is enabled, so a single-module build configures only
the root project and the requested module.

Release JARs are collected in `dist` and named `Fabricord-<version>.jar`.

Public versions use `YYYY.Minor.Patch`. The year is taken from the release
commit, while each compatibility module's `Minor.Patch` value is configured as
`version.<Minecraft version range>` in `version.properties`. The public version
is written to `fabric.mod.json`. Release JAR filenames use the full
GenCal-SemVer deep version, including the product generation, Git revision,
and supported Minecraft range. Modrinth version numbers combine the public
version and supported Minecraft range, while the uploaded filename retains the
complete deep version.

## Publishing

Provide a Modrinth personal access token with the `VERSION_CREATE` scope using
the `MODRINTH_TOKEN` environment variable or the user Gradle properties file:

```properties
modrinthToken=mrp_your_token
```

The user Gradle properties file is `~/.gradle/gradle.properties` and must not be
committed to the repository. Then publish every compatibility module:

```shell
./gradlew publishModrinth
```

All compatibility modules are built and tested first. Their Modrinth versions
are then published serially, starting with the oldest supported Minecraft
version.

Publish a single compatibility module with its `modrinth` task, for example:

```shell
./gradlew :1.20.3-1.20.4:modrinth
```

Every Modrinth version links to the GitHub Releases page for its changelog.

## Contributing

Bug reports and feature requests can be submitted through [GitHub Issues](https://github.com/K-Lqrs/Fabricord/issues). Pull requests are also accepted.

## License

Fabricord is licensed under the [Apache License 2.0](LICENSE).

## Status

![CodeFactor](https://www.codefactor.io/repository/github/ririf4/fabricord/badge)
![GitHub License](https://img.shields.io/github/license/ririf4/Fabricord?style=flat)
![GitHub commit activity](https://img.shields.io/github/commit-activity/t/ririf4/Fabricord?style=flat)
