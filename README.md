# CustomTitles

Per-player **titles** for **Paper 1.21.0–26.4.0**: a menu where players equip titles they own, admin commands with granular permissions, and an own **PlaceholderAPI** expansion that exposes the active title as a suffix for chat, TAB, scoreboards or any other consumer.

Titles are stored by CustomTitles itself (`titles.yml` and `players.yml`). CustomTitles does **not** write anything to LuckPerms; use the placeholders below in the plugin that renders names.

## Requirements

* Paper 1.21.0–26.4.0 (or a compatible fork)
* Java 21 for 1.21.x, Java 25 for 26.x
* Optional: PlaceholderAPI 2.11.6 or newer (placeholders are inactive without it; the menu and commands still work)

1.20.x is not supported.

## Build

```bash
mvn clean package
```

The plugin is written to `target/CustomTitles-2.1.0.jar`.

```bash
mvn test
```

## Install

1. Optional: put `PlaceholderAPI` in `plugins/`.
2. Put `CustomTitles-2.1.0.jar` in `plugins/`.
3. Restart the server. `plugins/CustomTitles/config.yml`, `messages.yml`, `messages_ru_RU.yml` and `titles.yml` are created on first start.
4. Put `%customtitles_suffix%` (or `%customtitles_suffix_mm%`) wherever the title should appear, for example in TAB:

```yaml
_DEFAULT_:
  tabsuffix: "%customtitles_suffix%"
  tagsuffix: "%customtitles_suffix%"
```

## How it works

* **Ownership is per player.** Creating a title does not give it to anyone. `/titles grant <player> <title>` adds it to that player's record; `/titles revoke` removes it. Only titles present in the player's record are rendered in the menu and can be equipped. The check is repeated server-side on every menu click, so a stale or forged menu cannot equip an ungranted title.
* **Active title.** Clicking an owned title sets it as active; clicking the same active title again clears it (toggle), as does the red dye. `/titles` opens the menu (aliases `/titul`, `/customtitles`).
* **Menu.** 28 titles per page, three sort modes (`NEWEST`, `OLDEST`, `CUSTOM`), active title marked in lore with an optional enchantment glint. `head` accepts `self`, `player:<name>` (or a bare player name), `material:<MATERIAL>`, `texture:<base64>[|<signature>]` (a texture URL is accepted too and encoded as a skin property) and `default` (resets to `default-head`). When omitted, `default-head` is used. Player-head profiles are applied only when they already contain textures (an online player's profile); untextured heads stay plain player heads, so the menu never causes blocking Mojang session-server lookups or timeout warnings on offline-mode servers. `texture:` heads carry their own texture property and therefore also work on offline-mode servers without any lookup.
* **Placeholders.** The expansion identifier is `customtitles`. Unknown placeholders return `null`; a known placeholder with no active title returns an empty string (`has_title` returns `false`). Non-empty suffix/title outputs end with a format reset (`§r` for legacy, `<reset>` for MiniMessage) so a bold or otherwise styled title never bleeds into the message, scoreboard line or tab entry after it.
* **Nested placeholders and Oraxen.** Title display text is MiniMessage (or `&`/`§` codes). If `placeholders.resolve-nested` is enabled, PlaceholderAPI placeholders inside the display are resolved once with a recursion guard — so `%oraxen_heart%`, `%oraxen_shift_4%` and similar glyph placeholders work in titles without Oraxen being a dependency. Use `%customtitles_suffix_mm%` / `%customtitles_title_mm%` to keep MiniMessage `<font:...>` tags for custom glyph fonts; `%customtitles_suffix%` / `%customtitles_title%` output legacy `§` codes.
* **Strict validation.** Title ids are lowercased and restricted to letters, digits, `_` and `-` (1–32 chars, Cyrillic allowed). Invalid, duplicate or nested `titles.yml` entries are skipped with a warning. On start and `/titles reload`, ownership of deleted titles is dropped and stale active titles are cleared.
* **Safe storage.** Reads use immutable snapshots and are safe from asynchronous placeholder threads. Writes build a YAML snapshot on the server thread, coalesce it on a single daemon writer per file and replace the file atomically through a temp file with bounded retry.
* **Lifecycle.** `config-version`, English/Russian messages with per-player locale (`ru` → Russian, otherwise English), per-command permissions, `enabled` master switch, async GitHub update check, debug toggle.

## Placeholders

| Placeholder | Output |
|---|---|
| `%customtitles_suffix%` | Active title with the configured leading space, legacy `§` codes, ending with `§r`; empty without a title |
| `%customtitles_suffix_mm%` | Same as above in MiniMessage format (keeps `<font:...>` tags), ending with `<reset>` |
| `%customtitles_title%` | Active title without the leading space, legacy `§` codes, ending with `§r` |
| `%customtitles_title_mm%` | Active title without the leading space, MiniMessage format, ending with `<reset>` |
| `%customtitles_title_id%` | Active title id (normalized); empty without a title |
| `%customtitles_has_title%` | `true` or `false` |

Placeholders are resolved for the player passed by the consumer (TAB calls them with the displayed player). When `enabled: false`, suffix/title outputs are empty and `has_title` is `false`.

## Configuration

`config.yml` is created on first start with inline comments.

| Key | Default | Meaning |
|---|---|---|
| `config-version` | `1` | Managed by the plugin |
| `language` | `en_EN` | Locale for console/non-player senders: `en_EN` or `ru_RU` |
| `player-locale` | `true` | Follow each player's Minecraft locale (`ru` → Russian, else English) |
| `update-check` | `true` | One async GitHub release check on startup |
| `enabled` | `true` | Master switch for the menu, state-changing commands and placeholders |
| `default-head` | `self` | Head used when a title has no `head`: `self`, `<player name>` or `material:<MATERIAL>` |
| `default-lore` | one grey line | Lore used when a title has no `lore` |
| `active-lore` | `<green>Active</green>` | Line appended to the active title |
| `sort-default` | `NEWEST` | Default menu sort: `NEWEST`, `OLDEST`, `CUSTOM` |
| `glint-active` | `true` | Enchantment glint on the active title head |
| `placeholders.leading-space` | `true` | Add a space before the title in suffix placeholders |
| `placeholders.resolve-nested` | `true` | Resolve nested PlaceholderAPI placeholders in title text (for example `%oraxen_heart%`) |
| `debug` | `false` | Verbose logging |

`titles.yml` format:

```yaml
titles:
  vip:
    display: '<gold>VIP</gold>'        # MiniMessage or &-codes
    lore: [ '<gray>VIP title</gray>' ]
    head: 'self'                        # optional: self | default | <player> | material:<MATERIAL> | texture:<base64>[|<signature>]
    custom: true
    order: 0
```

The head can also be changed in game without editing the file: `/titles sethead <id> <head>` (for example `/titles sethead vip material:GOLD_INGOT`, `/titles sethead vip player:Notch`, `/titles sethead vip texture:<base64 value>` or `/titles sethead vip default` to return to `default-head`).

`players.yml` stores `players.<uuid>.name`, `players.<uuid>.titles` and `players.<uuid>.active`.

## Commands and permissions

| Command | Permission | Description |
|---|---|---|
| `/titles` | `customtitles.use` | Open your title menu |
| `/titles help` | `customtitles.command.help` | Command list |
| `/titles open <player>` | `customtitles.command.open` | Open the title menu for another online player |
| `/titles create <id> [display...]` | `customtitles.command.create` | Create a title (next `order`, `custom: true`) |
| `/titles delete <id>` | `customtitles.command.delete` | Delete a title and revoke it from every player |
| `/titles list` | `customtitles.command.list` | List all titles |
| `/titles info <id>` | `customtitles.command.info` | Show title details, head source and owner count |
| `/titles sethead <id> <head>` | `customtitles.command.sethead` | Change the menu icon: `self`, `default`, `player:<name>`, `material:<MATERIAL>` or `texture:<base64>[|<signature>]` |
| `/titles grant <player> <id>` | `customtitles.command.grant` | Grant a title to an online or offline player |
| `/titles revoke <player> <id>` | `customtitles.command.revoke` | Revoke a title (clears it if active) |
| `/titles reload` | `customtitles.command.reload` | Reload config, messages and titles, re-validate ownership |
| `/titles debug` | `customtitles.command.debug` | Toggle debug logging |

`customtitles.admin` (default `op`) has every `customtitles.command.*` node as a child, so LuckPerms-compatible permission trees can grant either the whole admin tree or single commands. `customtitles.use` defaults to `true`. Aliases of `/titles`: `/titul`, `/customtitles`.

## Localization

`messages.yml` and `messages_ru_RU.yml` contain every command reply and all menu texts (MiniMessage). `player-locale: true` picks Russian for players whose Minecraft language is Russian and English for everyone else; console and non-player senders use `language`. Missing Russian keys fall back to the bundled English defaults.

## Migration from Titles 1.0.0

* On first start CustomTitles copies `players.yml` and `titles.yml` from `plugins/Titles/` to `plugins/CustomTitles/` when the target files do not exist. Existing target files are never overwritten. The old folder is left untouched.
* Config and messages were restructured: start from the new `plugins/CustomTitles/config.yml` and `messages*.yml`. Old suffix keys (`suffix-priority`, `none-suffix`, `suffix-leading-space`) are ignored with one log line; `menu-title` moved to `messages.yml` (`menu.title`).
* Titles 1.0.0 wrote user suffix nodes into LuckPerms at priority `10000`. CustomTitles no longer reads or writes LuckPerms. Remove those old nodes using your LuckPerms tooling if you no longer want `%luckperms_suffix%` to show them.
* The root command `/grant titul <player> <title>` was removed (it occupied the generic `/grant` namespace). Use `/titles grant <player> <title>`.

## Compatibility notes

* **PlaceholderAPI** — soft dependency. Without it the expansion is not registered, the menu and commands still function.
* **TAB** — consume `%customtitles_suffix%` (legacy `§`) or `%customtitles_suffix_mm%` (MiniMessage, for font tags). Placeholders are read from immutable snapshots, so TAB's asynchronous refreshes are safe; keep a reasonable refresh interval in TAB.
* **Oraxen** — optional and not a dependency. Glyph placeholders such as `%oraxen_heart%` inside a title are resolved through PlaceholderAPI; glyph characters and `<font:...>` tags are preserved (`_mm` output keeps font tags). If Oraxen is absent, unresolved `%oraxen_...%` text stays literal.
* No packet rewriting, no world changes, no LuckPerms or Vault requirement.

## License

MIT — see `LICENSE`.
