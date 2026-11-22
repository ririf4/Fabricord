# Message formatting

[日本語](MESSAGE_FORMAT_JA.md)

Fabricord uses the same formatting in Minecraft-to-Discord chat,
Discord-to-Minecraft chat, and join/leave/death/advancement notifications.
Server start/stop message templates also accept this format. Bot activity text
and console output do not interpret formatting tags.

## Quick start

```yaml
UseAnsiColorsInDiscord: false
MinecraftToDiscordMessageFormat: "<green><bold>{player}</bold></green> » {message}"
DiscordToMinecraftMessageFormat: "<aqua>[Discord] <bold>{user}</bold></aqua> » {message}"
PlayerDeathMessage: "<red>💀 {message}</red>"
PlayerAdvancementMessage: "<gold>{player}</gold> earned <underline>{advancement}</underline>"
```

Edit the matching settings in `fabricord/config.yml`, then reload Fabricord's
configuration or restart the server. These examples change the relayed message
text; they do not change which events or channels are enabled.

## Changing Discord username colors in Minecraft

In `fabricord/config.yml`, wrap `{user}` in a color tag in
`DiscordToMinecraftMessageFormat`:

```yaml
DiscordToMinecraftMessageFormat: "[Discord{role_prefix}] <gold>{user}</gold> » {message}"
```

This displays the Discord sender's name in gold. The `[Discord | Role]` prefix
and separator retain their default aqua color, and the message body remains
white unless the message itself contains formatting. With no role, the prefix
is simply `[Discord]`. This applies the same username color to every Discord sender.

Change both `gold` tags to another supported color, for example
`<red>{user}</red>` or `<#55ff55>{user}</#55ff55>` (RGB values are mapped to the
nearest Minecraft color). Close the tag immediately after `{user}` to keep the
chosen color confined to the name. You can also nest decorations, for example
`<gold><bold>{user}</bold></gold>`.

Run `/fabricord reload` as a server administrator, or restart the server, to apply
the setting. `UseAnsiColorsInDiscord` controls outgoing Discord messages and is
not needed for Minecraft username colors. Display names are inserted literally;
tags in a user's Discord display name do not change the configured name style.

## Server start/stop messages in embed boxes

To display server start and stop notifications in boxes like join/death events,
enable the following option in `fabricord/config.yml`:

```yaml
UseEmbedsForServerMessages: true
ServerStartMessage: ":white_check_mark: **Server has started!**"
ServerStopMessage: ":octagonal_sign: **Server has stopped!**"
```

By default, the start embed has a green border and the stop embed has a red border. The
configured message appears in its description without a player name/avatar header.
Both notifications still support server placeholders and formatting tags, and
`UseAnsiColorsInDiscord` controls whether their text uses ANSI colors. The border
color is independent of the text color. Long descriptions are split into embeds.

The option defaults to `false`, which keeps normal text messages. Config schema
2.3.0 adds the option to older configs with that default, preserving existing
templates, blank notifications, and channel choices. A blank `ServerStartMessage`
or `ServerStopMessage` still disables that notification, including in embed mode.

The destinations remain `LogChannels.SERVER_START` and `LogChannels.SERVER_STOP`,
with the usual fallback to `LogChannels.DEFAULT`. Run `/fabricord reload` or
restart the server after changing the option.

## Event embed border colors

Set notification border colors independently from the message text using
`EmbedColors` in `fabricord/config.yml`:

```yaml
UseEmbedsForServerMessages: true
EmbedColors:
  SERVER_START: "#57F287"
  SERVER_STOP: "#ED4245"
  JOIN: "#57F287"
  LEAVE: "#ED4245"
  DEATH: "#2B2D31"
  ADVANCEMENT: "#FEE75C"
```

Each value must be a quoted six-digit RGB color in `"#RRGGBB"` format. These
colors retain their full RGB values; unlike text colors, they are not mapped to
the Minecraft palette. The override also applies to every part of a split embed.
Color names, three-digit shorthand, and alpha values are not accepted.

Only configured events change color. Missing, blank (`""`), or invalid values use
the event's existing default. Event names are case-insensitive; `SERVER_START`
and `ServerStart` both work. The supported notification types and defaults are:

| Event | Notification | Default border |
| --- | --- | --- |
| `SERVER_START` | Server startup | `#00FF00` (green) |
| `SERVER_STOP` | Server shutdown | `#FF0000` (red) |
| `JOIN` | Player joins | `#00FF00` (green) |
| `LEAVE` | Player leaves | `#FF0000` (red) |
| `DEATH` | Player death | `#2B2D31` (dark gray) |
| `ADVANCEMENT` | Advancement completion | `#FEE75C` (yellow) |

Server start/stop colors take effect when `UseEmbedsForServerMessages` is `true`.
Other player event notifications already use embeds. This setting controls the
border; use formatting tags and `UseAnsiColorsInDiscord` for the text inside it.

Config schema 2.4.0 adds `EmbedColors` with blank values, keeping existing colors,
templates, and destinations. Run `/fabricord reload` or restart the server after
editing the colors. Set a value back to `""` to restore that event's default.

## Template settings and blank values

Every template in this table supports the common server placeholders listed in
the next section, plus the placeholders in its own row.

| Setting | Additional placeholders | Behavior when blank (`""`) |
| --- | --- | --- |
| `ServerStartMessage` | None | Do not send the start notification. |
| `ServerStopMessage` | None | Do not send the stop notification. |
| `PlayerJoinMessage` | `{player}`, `{uuid}` | Do not send the join notification. |
| `PlayerLeaveMessage` | `{player}`, `{uuid}` | Do not send the leave notification. |
| `MinecraftToDiscordMessageFormat` | `{player}`, `{uuid}`, `{message}` | Use `{player} » {message}` in `classic` style, or `{message}` in `modern` style. |
| `DiscordToMinecraftMessageFormat` | `{user}`, `{role}`, `{role_prefix}`, `{message}` | Use `[Discord{role_prefix}] {user} » {message}`. |
| `PlayerDeathMessage` | `{player}`, `{uuid}`, `{message}` | Use `{message}`. Disable notifications with `DisableDeathMessages: true`. |
| `PlayerAdvancementMessage` | `{player}`, `{uuid}`, `{advancement}` | Use the built-in `{player} has made the advancement {advancement}` message. Disable notifications with `DisableAdvancementMessages: true`. |

Whitespace-only values count as blank. The generated English/Japanese config may
already contain localized example text; a blank value uses the behavior above.
`WillSends` selects Minecraft-to-Discord chat and join/leave/death/advancement
events. It does not select server start/stop notifications. `LogChannels` controls
destinations; the death/advancement disable options and `IgnoredAdvancements` also
remain effective.

`MessageStyle: "modern"` sends Minecraft chat through a webhook with the player's
name and avatar; its default message omits the name because the webhook shows it.
`classic` includes the name in the message itself.

## Placeholders

Write a placeholder as `{name}` or `%name%`. Names are case-insensitive, so
`{PLAYER}` and `%player%` refer to the same value. Unknown or unavailable
placeholders remain unchanged: `{message}` in an advancement template appears
literally as `{message}`.

### Common server placeholders

| Placeholder | Value |
| --- | --- |
| `{count}` | Current number of online players. |
| `{max}` | Server's maximum player count. |
| `{tps}` | Estimated TPS, formatted with two decimal places, for example `20.00`. |
| `{mspt}` | Average milliseconds per server tick, with two decimal places. |
| `{uptime}` | Time since server startup, for example `2h 15m` or `1d 2h 15m`. |
| `{version}` | Minecraft server version, rather than the Fabricord mod version. |
| `{world_time}` | Overworld time in ticks within the current day (`0`–`23999`), not a clock string. |
| `{loaded_chunks}` | Total loaded chunks across the server's worlds. |

### Message-specific placeholders

| Placeholder | Value |
| --- | --- |
| `{player}` | Minecraft player's name. |
| `{uuid}` | Minecraft player's UUID. |
| `{user}` | Discord sender's display name. |
| `{role}` | Discord sender's highest role name, or an empty string if none. |
| `{role_prefix}` | ` \| ` followed by that role name, or an empty string if none. |
| `{advancement}` | Advancement title. Available only in `PlayerAdvancementMessage`. |
| `{message}` in chat templates | Chat body without the sender's name or prefix. |
| `{message}` in `PlayerDeathMessage` | Complete Minecraft death message, including the player and cause of death. |

For example, if Minecraft generates `Steve was slain by Zombie`, then
`PlayerDeathMessage: "💀 {message}"` sends `💀 Steve was slain by Zombie`.
Adding `{player}` in front of `{message}` would repeat Steve's name.

## Colors and decorations

| Syntax | Meaning |
| --- | --- |
| `<red>text</red>` | Apply a named color. |
| `<#ff5555>text</#ff5555>` | Apply the nearest Minecraft color to a six-digit RGB hex value. |
| `<bold>text</bold>` or `<b>text</b>` | Bold. |
| `<italic>text</italic>` or `<i>text</i>` | Italic. |
| `<underline>text</underline>` or `<u>text</u>` | Underline. |
| `<strikethrough>text</strikethrough>` or `<s>text</s>` | Strikethrough. |
| `<reset>` | Clear active tags and restore the initial style. No closing tag. |
| `<br>` | Insert a newline. No closing tag. |
| `\<` | Display a literal `<` instead of opening a tag. |

Tags are case-insensitive and can be nested. Each closing tag restores the
enclosing style. Unrecognized tags remain literal text. Escape a backslash as
`\\` inside YAML double quotes; see the YAML examples below.

Available colors are `black`, `dark_blue`, `dark_green`, `dark_aqua`,
`dark_red`, `dark_purple`, `gold`, `gray`, `dark_gray`, `blue`, `green`, `aqua`,
`red`, `light_purple`, `yellow`, and `white`. Use matching tags such as
`<red>text</red>`. Hex tags such as `<#ff5555>text</#ff5555>` are mapped to the
nearest of these 16 colors so the same templates work on all supported
Minecraft versions.

Close tags in reverse opening order: `<red><bold>text</bold></red>`.
An unmatched closing tag remains literal text. Unclosed opening tags continue to
the end of that template or message. `<reset>` clears the tag stack, so do not
add closing tags for tags already cleared by a reset.

### Formatting inserted values

The contents of `{message}` can contain tags or ANSI formatting too. Other
values, such as player names, Discord display names and advancement titles,
are inserted as literal text. Formatting within a message cannot change the
enclosing template's style or expand additional placeholders.
Minecraft interprets the shared tags and ANSI; Discord's own Markdown syntax
is not converted to Minecraft decorations. Only relayed messages are formatted;
this does not replace Minecraft's local player-chat renderer.
For Discord-to-Minecraft chat without explicit colors, the prefix is aqua and
the message body is white.

## Discord colors

```yaml
UseAnsiColorsInDiscord: false
```

With `false` (the default), Discord omits colors and uses Markdown for bold,
italic, underline and strikethrough. Minecraft still displays the colors.
For example, `<red><bold>Warning</bold></red>` becomes `**Warning**` on Discord.
Existing Discord Markdown in templates continues to pass through.

Configuration schema 2.2.0 adds the boolean automatically when an older
configuration is loaded, preserving existing values (including blank
notifications). The new option defaults to `false`.

With `true`, messages containing colors are rendered in fenced `ansi` code
blocks, including event embed descriptions. Messages without colors still use
Markdown. Discord's ANSI output uses eight foreground colors, bold and
underline. Italic and strikethrough are omitted inside ANSI blocks; Minecraft
keeps these decorations. Display depends on the Discord client, and links and
mentions inside code blocks are displayed as text. The 16 Minecraft colors
share the smaller ANSI palette. This setting controls outgoing chat and event
notifications; slash-command response embeds keep their existing presentation.

Player event notifications display the player's name and avatar in the embed
author header, with the formatted event message in its description. The embed
border retains the event's existing color. Long messages are split with
complete formatting into Discord's message/description limits.

## ANSI generator output

Fabricord accepts ANSI SGR sequences, with or without a surrounding Discord
`ansi` code block, in chat messages. Copied generator output can therefore be
forwarded to Minecraft with its colors and supported decorations.

In YAML templates, encode the ESC character as `\u001b` inside double quotes:

```yaml
MinecraftToDiscordMessageFormat: "\u001b[1;32m{player}\u001b[0m » {message}"
```

Raw ESC characters pasted from a generator are not valid YAML; replace them
with `\u001b`, or use the readable tags instead. Supported SGR codes are reset
(`0`), bold (`1`/`22`), italic (`3`/`23`), underline (`4`/`24`), strikethrough
(`9`/`29`), foreground colors (`30–37`, `90–97`, `39`), and indexed/RGB
foreground colors (`38;5;n`, `38;2;r;g;b`). Extended colors are mapped to the
Minecraft palette. Background colors and terminal commands such as cursor
movement are ignored because they have no shared Minecraft/Discord text
equivalent.

`BotActivityMessage` and `PlayerCountActivityFormat` accept the common server
placeholders, but do not apply colors or decorations. Console output does not
interpret the formatting tags either.

## YAML quoting and multiline text

Use quoted YAML strings for templates, especially when they contain `#`, `:`, or
other YAML punctuation. Single quotes keep backslashes literal; double quotes
interpret YAML escape sequences.

```yaml
# Either setting displays the literal text <red> before the chat body.
MinecraftToDiscordMessageFormat: '\<red> {message}'
DiscordToMinecraftMessageFormat: "\\<red> {message}"
```

Use `\n` inside double quotes, `<br>`, or a YAML block scalar for newlines:

```yaml
ServerStartMessage: "<green><bold>Server started</bold></green><br>Players: {count}/{max}"
ServerStopMessage: |-
  <red><bold>Server stopped</bold></red>
  Uptime: {uptime}
```

`|-` preserves line breaks and removes the final trailing newline. To include a
single quote inside a single-quoted YAML string, double it: `'Server''s online'`.
For ANSI templates, use double quotes with `\u001b`; a single-quoted
`'\u001b[31mRed'` contains literal backslash characters and does not apply ANSI color.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| A placeholder is displayed unchanged | Check the spelling and whether that setting provides the placeholder. Values do not recursively expand placeholders. |
| Colors appear in Minecraft but not Discord | This is expected with `UseAnsiColorsInDiscord: false`. Enable it for outgoing ANSI colors. |
| Italic or strikethrough disappears in Discord | Colored ANSI blocks support bold and underline only. Colorless Markdown messages keep these decorations. |
| A tag appears as text | Check its name, YAML escaping, and closing order. Discord Markdown is not parsed as Minecraft styling. |
| A blank template still sends a message | Blank chat, death, and advancement templates select defaults. Use the event settings to disable sending. |
| A configured event does not send | Check `WillSends`, `LogChannels`, and the relevant disable/ignore options. Templates alone do not enable events. |
| A mention or link is plain text | Discord ANSI code blocks do not provide clickable mentions or links. |
