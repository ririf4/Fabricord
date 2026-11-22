# メッセージテンプレートとフォーマット

[English](MESSAGE_FORMAT.md)

Fabricordでは、MinecraftとDiscordの相互チャット、参加・退出・死亡・進捗通知、
サーバー起動・停止通知に共通のフォーマットを使用できます。
このガイドでは、設定項目ごとのプレースホルダー、文字色・装飾、ANSI、YAMLでの書き方を説明します。

## 設定例

`fabricord/config.yml`の該当項目を編集して、設定を再読み込みするかサーバーを再起動してください。

```yaml
UseAnsiColorsInDiscord: false
MinecraftToDiscordMessageFormat: "<green><bold>{player}</bold></green> » {message}"
DiscordToMinecraftMessageFormat: "<aqua>[Discord] <bold>{user}</bold></aqua> » {message}"
PlayerDeathMessage: "<red>💀 {message}</red>"
PlayerAdvancementMessage: "<gold>{player}</gold> が進捗「<underline>{advancement}</underline>」を達成しました"
```

この例ではMinecraft側に色を表示し、Discord側は色を付けず、対応する装飾をMarkdownで表示します。
Discordにも色を付ける場合は`UseAnsiColorsInDiscord: true`にしてください。
テンプレートの変更だけでは、送信するイベントやチャンネルは有効になりません。

## Discordから届くチャットのユーザー名の色を変える

`fabricord/config.yml`の`DiscordToMinecraftMessageFormat`で、
`{user}`だけを色タグで囲んでください。

```yaml
DiscordToMinecraftMessageFormat: "[Discord{role_prefix}] <gold>{user}</gold> » {message}"
```

この例では、Discordの送信者名だけが金色になります。
`[Discord | ロール名]`の接頭辞と区切り文字は標準の水色、本文は標準の白のままです。
本文自体に装飾がある場合は、その装飾を反映します。ロールがない場合の接頭辞は`[Discord]`です。
すべてのDiscord送信者に、同じユーザー名の色を適用します。

別の色にするには、開きタグと閉じタグの両方を変更します。
たとえば`<red>{user}</red>`なら赤、`<#55ff55>{user}</#55ff55>`なら指定RGB値に最も近いMinecraftの色になります。
名前の直後でタグを閉じると、本文や区切り文字に色が引き継がれません。
`<gold><bold>{user}</bold></gold>`のように、色と太字を組み合わせることもできます。

変更後はサーバー管理者として`/fabricord reload`を実行するか、サーバーを再起動してください。
`UseAnsiColorsInDiscord`はDiscordへの送信時の設定なので、Minecraft側の名前の色を変えるために有効にする必要はありません。
Discord表示名は文字として挿入するため、表示名に含まれるタグで設定した色や装飾が変わることはありません。

## サーバーの起動・停止通知をEmbedの枠で表示する

参加・死亡通知と同じように枠付きで表示するには、`fabricord/config.yml`で以下を指定してください。

```yaml
UseEmbedsForServerMessages: true
ServerStartMessage: ":white_check_mark: **サーバーが起動しました！**"
ServerStopMessage: ":octagonal_sign: **サーバーが停止しました！**"
```

標準では、起動通知は緑、停止通知は赤の枠で表示します。設定した文面をEmbedの本文に表示し、
プレイヤー名やアバターの見出しは付けません。
サーバー情報のプレースホルダーと装飾タグも引き続き使用でき、
本文のANSI色は`UseAnsiColorsInDiscord`で切り替えます。枠の色は本文の文字色とは独立しています。
長い本文は複数のEmbedに分割します。

初期値は`false`で、従来の通常メッセージとして送信します。
設定形式2.3.0への更新時に、既存の文面・空欄による無効化・送信先を保持して、この項目を`false`で追加します。
Embed形式でも、`ServerStartMessage`または`ServerStopMessage`を空欄にすると該当通知を無効にできます。

送信先は引き続き`LogChannels.SERVER_START`と`LogChannels.SERVER_STOP`です。
個別の送信先が空の場合は`LogChannels.DEFAULT`を使います。
変更後は`/fabricord reload`を実行するか、サーバーを再起動してください。

## イベント通知のEmbed枠色を変える

`fabricord/config.yml`の`EmbedColors`で、通知の種類ごとに枠色を指定できます。
本文の文字色とは独立した設定です。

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

色は、引用符付きの`"#RRGGBB"`形式で6桁のRGB値を指定してください。
枠色には指定したRGB値をそのまま使用し、本文の文字色のようなMinecraftの16色への近似は行いません。
長文が複数のEmbedに分割される場合も、それぞれ同じ枠色を使います。
色名・3桁の省略記法・透明度付きの値には対応しません。

指定したイベントだけ色が変わります。未設定・空欄（`""`）・不正な値の場合は、イベントごとの標準色を使います。
イベント名の大文字・小文字は区別せず、`SERVER_START`と`ServerStart`のどちらでも指定できます。
対象となる通知と標準色は次のとおりです。

| イベント名 | 通知 | 標準の枠色 |
| --- | --- | --- |
| `SERVER_START` | サーバー起動 | `#00FF00`（緑） |
| `SERVER_STOP` | サーバー停止 | `#FF0000`（赤） |
| `JOIN` | プレイヤー参加 | `#00FF00`（緑） |
| `LEAVE` | プレイヤー退出 | `#FF0000`（赤） |
| `DEATH` | プレイヤー死亡 | `#2B2D31`（濃い灰色） |
| `ADVANCEMENT` | 進捗達成 | `#FEE75C`（黄） |

起動・停止通知の枠色を使うには、`UseEmbedsForServerMessages: true`も指定してください。
プレイヤーのイベント通知は元からEmbed形式です。
本文の文字色は、装飾タグと`UseAnsiColorsInDiscord`で設定します。

設定形式2.4.0への更新時に`EmbedColors`を空欄で追加し、既存の色・文面・送信先を保持します。
変更後は`/fabricord reload`を実行するか、サーバーを再起動してください。
値を`""`に戻すと、該当イベントの標準色に戻ります。

## 対象の設定と空欄時の動作

以下のすべてのテンプレートで、後述の「共通のサーバー情報」を使用できます。
それに加えて、各行のプレースホルダーが使用できます。

| 設定項目 | 追加で使えるプレースホルダー | 空欄（`""`）にした場合 |
| --- | --- | --- |
| `ServerStartMessage` | なし | サーバー起動通知を送信しません。 |
| `ServerStopMessage` | なし | サーバー停止通知を送信しません。 |
| `PlayerJoinMessage` | `{player}`、`{uuid}` | 参加通知を送信しません。 |
| `PlayerLeaveMessage` | `{player}`、`{uuid}` | 退出通知を送信しません。 |
| `MinecraftToDiscordMessageFormat` | `{player}`、`{uuid}`、`{message}` | `classic`では`{player} » {message}`、`modern`では`{message}`を使用します。 |
| `DiscordToMinecraftMessageFormat` | `{user}`、`{role}`、`{role_prefix}`、`{message}` | `[Discord{role_prefix}] {user} » {message}`を使用します。 |
| `PlayerDeathMessage` | `{player}`、`{uuid}`、`{message}` | `{message}`を使用します。無効化には`DisableDeathMessages: true`を指定してください。 |
| `PlayerAdvancementMessage` | `{player}`、`{uuid}`、`{advancement}` | 組み込みの`{player} has made the advancement {advancement}`を使用します。無効化には`DisableAdvancementMessages: true`を指定してください。 |

空白だけの値も空欄として扱います。生成される日英の設定ファイルには翻訳済みの文面が入っている場合がありますが、
空欄にしたときは上の動作になります。
`WillSends`はMinecraftからDiscordへのチャット・参加・退出・死亡・進捗の送信を選択します。
サーバー起動・停止通知はこの一覧では制御しません。送信先は`LogChannels`で指定し、
死亡・進捗通知の無効化設定と`IgnoredAdvancements`による除外設定も引き続き適用されます。

`MessageStyle: "modern"`ではWebhookの表示名とアバターにプレイヤー情報を表示するため、
チャット本文の標準形式は名前を含まない`{message}`です。`classic`では本文に名前を含めます。

## プレースホルダー

`{名前}`または`%名前%`で値を埋め込みます。名前の大文字・小文字は区別しません。
たとえば`{PLAYER}`と`%player%`は同じ値に置き換わります。

そのテンプレートで使えない名前や不明な名前は、書いた文字列のまま表示されます。
たとえば進捗通知で`{message}`を使用すると、`{message}`という文字がそのまま残ります。

### 共通のサーバー情報

| プレースホルダー | 内容 |
| --- | --- |
| `{count}` | 現在オンラインのプレイヤー数。 |
| `{max}` | サーバーの最大プレイヤー数。 |
| `{tps}` | 推定TPS。`20.00`のように小数点以下2桁で表示します。 |
| `{mspt}` | サーバーの1tickあたりの平均処理時間（ミリ秒）。小数点以下2桁で表示します。 |
| `{uptime}` | サーバー起動からの経過時間。例: `2h 15m`、`1d 2h 15m`。 |
| `{version}` | Minecraftサーバーのバージョン。Fabricord自体のバージョンではありません。 |
| `{world_time}` | オーバーワールドの1日内の時刻をtickで表した値（`0`～`23999`）。時分形式ではありません。 |
| `{loaded_chunks}` | サーバー内の各ワールドで読み込まれているチャンク数の合計。 |

### メッセージ固有の情報

| プレースホルダー | 内容 |
| --- | --- |
| `{player}` | Minecraftのプレイヤー名。 |
| `{uuid}` | MinecraftのプレイヤーUUID。 |
| `{user}` | Discordの送信者の表示名。 |
| `{role}` | Discordの送信者の最上位ロール名。該当ロールがなければ空文字。 |
| `{role_prefix}` | ` \| `に最上位ロール名を続けた文字列。該当ロールがなければ空文字。 |
| `{advancement}` | 達成した進捗のタイトル。`PlayerAdvancementMessage`でのみ使用できます。 |
| チャットの`{message}` | 送信者名や接頭辞を含まないチャット本文。 |
| 死亡通知の`{message}` | プレイヤー名と死因を含む、Minecraftが生成した死亡メッセージ全文。 |

たとえばMinecraftが`Steve was slain by Zombie`を生成した場合、
`PlayerDeathMessage: "💀 {message}"`は`💀 Steve was slain by Zombie`になります。
ここにさらに`{player}`を付けると、プレイヤー名が重複します。

## 色と文字装飾

| 書き方 | 効果 |
| --- | --- |
| `<red>文字</red>` | 名前で指定した文字色。 |
| `<#ff5555>文字</#ff5555>` | 6桁のRGB値に最も近いMinecraftの文字色。 |
| `<bold>文字</bold>`、`<b>文字</b>` | 太字。 |
| `<italic>文字</italic>`、`<i>文字</i>` | 斜体。 |
| `<underline>文字</underline>`、`<u>文字</u>` | 下線。 |
| `<strikethrough>文字</strikethrough>`、`<s>文字</s>` | 取り消し線。 |
| `<reset>` | 有効なタグをすべて解除して、そのテンプレート・本文の初期状態に戻します。閉じタグは不要です。 |
| `<br>` | 改行。閉じタグは不要です。 |
| `\<` | タグを開始せず、文字としての`<`を表示します。 |

タグ名の大文字・小文字は区別しません。使用できる色名は以下の16色です。

```text
black       dark_blue    dark_green   dark_aqua
dark_red    dark_purple  gold         gray
dark_gray   blue         green        aqua
red         light_purple yellow       white
```

RGB指定もこの16色のうち最も近い色に変換します。すべての対応Minecraftバージョンで共通の表示にするため、
指定したRGB値そのものの表示にはなりません。

タグを入れ子にすると、閉じタグで外側の装飾に戻ります。開いた順序とは逆の順序で閉じてください。

```text
<red>赤い文字 <bold>赤い太字</bold> 再び赤い文字</red> 標準の文字
```

不明なタグや、開いたタグと対応しない閉じタグはそのまま文字として残ります。
閉じていないタグは、そのテンプレート・本文の末尾まで適用されます。
`<reset>`はタグの入れ子も解除するため、解除済みのタグの閉じタグは付けないでください。

### 埋め込む値の扱い

`{message}`の本文に含まれるタグやANSIも解釈します。一方、プレイヤー名、Discord表示名、
進捗タイトルなどは文字として挿入し、それらの値に含まれるタグを装飾としては解釈しません。
置き換えた値の中のプレースホルダーを、さらに展開することもありません。

本文内の`<reset>`は、その本文を包むテンプレートの装飾には影響しません。
たとえば`<red>{message}</red>`では、本文内でリセットしても本文の初期色は赤です。

Minecraft側では共通タグとANSIを解釈しますが、Discordの`**太字**`などのMarkdownは
Minecraftの装飾に変換しません。明示的な色がないDiscordからのチャットでは、接頭辞は水色、本文は白になります。
この機能は中継される文面に適用され、Minecraft内の通常のローカルチャット表示を置き換えるものではありません。

## Discordでの色表示

`UseAnsiColorsInDiscord`は、Discordへ送るチャットとイベント通知の本文の表示方法を切り替えます。
Minecraft側の色・装飾には影響しません。スラッシュコマンドの応答Embedの表示形式も変えません。

| 設定 | Discordでの表示 |
| --- | --- |
| `false`（初期値） | 色を省略し、太字・斜体・下線・取り消し線をMarkdownで表示します。 |
| `true` | 色付きの文面を`ansi`コードブロックで表示します。色のない文面はMarkdownのままです。 |

たとえば`<red><bold>警告</bold></red>`は、`false`ではDiscord上で`**警告**`として送信されます。
テンプレートに直接書いたDiscordのMarkdownもそのまま通ります。

ANSI表示には次の制約があります。

- 文字色は8色に集約されます。Minecraftの16色が同じANSI色に変換される場合があります。
- ANSIブロックでは太字と下線を表示し、斜体と取り消し線は省略します。Minecraft側には残ります。
- コードブロック内のメンションやリンクは、クリックできるメンションやリンクになりません。
- 見え方はDiscordクライアントによって異なります。

プレイヤーのイベント通知では、Embedの見出しにプレイヤー名とアバター、説明欄に整形した本文を表示します。
Embedの枠の色はイベントごとの色を維持します。長いメッセージは、装飾を保ちながらDiscordの文字数制限に合わせて分割します。

設定形式2.2.0より前の設定を読み込んだ場合は、既存の値や通知の空欄設定を維持しながら、
`UseAnsiColorsInDiscord: false`を追加します。

## ANSIジェネレーターの出力

チャット本文では、ANSI SGRの制御文字を含むテキストを読み込めます。
Discordの`ansi`コードブロックで囲まれた出力にも対応するため、
ジェネレーターからコピーした文字色・装飾をMinecraftへ中継できます。

YAMLのテンプレートでは、ESC文字を二重引用符内の`\u001b`で表してください。

```yaml
MinecraftToDiscordMessageFormat: "\u001b[1;32m{player}\u001b[0m » {message}"
```

生のESC文字を直接貼り付けると有効なYAMLになりません。`\u001b`に置き換えるか、
読みやすい`<green>`などのタグを使ってください。

| SGRコード | 対応する効果 |
| --- | --- |
| `0` | 初期状態に戻す。 |
| `1` / `22` | 太字の有効化 / 解除。 |
| `3` / `23` | 斜体の有効化 / 解除。 |
| `4` / `24` | 下線の有効化 / 解除。 |
| `9` / `29` | 取り消し線の有効化 / 解除。 |
| `30`～`37`、`90`～`97` | 文字色。 |
| `39` | 文字色を初期状態に戻す。 |
| `38;5;n` | インデックスで指定した文字色。Minecraftの色に近似します。 |
| `38;2;r;g;b` | RGBで指定した文字色。Minecraftの色に近似します。 |

背景色、カーソル移動などの端末操作は表示に反映しません。
Botのアクティビティ文面とコンソール出力は、このガイドの装飾タグを解釈しません。
`BotActivityMessage`と`PlayerCountActivityFormat`では共通のサーバー情報のプレースホルダーを使用できますが、
色・文字装飾は適用されません。

## YAMLの引用符・エスケープ・改行

テンプレートは引用符で囲んでください。特に`#`や`:`を含む文面では、YAMLの構文と区別する必要があります。
単一引用符はバックスラッシュをそのまま保持し、二重引用符はYAMLのエスケープを解釈します。

```yaml
# どちらも本文の前に、装飾ではなく「<red>」という文字を表示します。
MinecraftToDiscordMessageFormat: '\<red> {message}'
DiscordToMinecraftMessageFormat: "\\<red> {message}"
```

改行には二重引用符内の`\n`、`<br>`、またはYAMLのブロック形式を使えます。

```yaml
ServerStartMessage: "<green><bold>サーバー起動</bold></green><br>オンライン: {count}/{max} 人"
ServerStopMessage: |-
  <red><bold>サーバー停止</bold></red>
  稼働時間: {uptime}
```

`|-`は行ごとの改行を保持し、末尾の改行だけを取り除きます。
単一引用符の中で`'`を表示するには、`'Server''s online'`のように2つ重ねます。
ANSIの`\u001b`は二重引用符内で使ってください。
`'\u001b[31m赤'`のように単一引用符で囲むと、文字列のままになりANSI色は付きません。

## 困ったとき

| 症状 | 確認すること |
| --- | --- |
| `{名前}`がそのまま表示される | 名前の綴りと、その設定で使えるプレースホルダーを確認してください。置き換えた値の再展開は行いません。 |
| Minecraftには色が付くのにDiscordには付かない | `UseAnsiColorsInDiscord: false`では正常です。Discordにも色を付けるには`true`にします。 |
| Discordで斜体・取り消し線が消える | 色付きANSIブロックは太字と下線のみ対応します。色のないMarkdown表示では使用できます。 |
| タグがそのまま表示される | タグ名、閉じる順序、YAMLでのエスケープを確認してください。DiscordのMarkdownはMinecraftの装飾にはなりません。 |
| 空欄にしてもメッセージが送られる | チャット・死亡・進捗の空欄は標準形式への切り替えです。送信自体の無効化にはイベント設定を使ってください。 |
| 文面を設定しても通知されない | `WillSends`、`LogChannels`、該当イベントの無効化・除外設定を確認してください。 |
| メンションやリンクが文字だけになる | DiscordのANSIコードブロック内ではクリックできるメンション・リンクになりません。 |
