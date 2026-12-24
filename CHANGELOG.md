# Changelog

## 2.1.0

* **Active-title toggle:** clicking an owned title that is already active now clears it instead of re-selecting it with a success message; clicking it again equips it. `TitleService.toggle` owns this logic and the menu uses it.
* **Configurable menu heads:** added `/titles sethead <id> <head>` (`customtitles.command.sethead`, child of `customtitles.admin`) and extended `head` syntax with `player:<name>` alias and self-contained `texture:<base64>[|<signature>]` (or `texture:<url>`) heads. Texture heads work offline because the profile carries its own texture property and no Mojang lookup runs. `default` resets to `default-head`. `/titles info` now shows the head source; `/titles sethead` has tab completion for `default`, `self` and online players.
* **Messages:** `messages.yml` and `messages_ru_RU.yml` gained `head-set` and `invalid-head`; `/titles help` and usage list `sethead`. All messages remain editable in `plugins/CustomTitles/` and are reloaded with `/titles reload`.
* **Tests:** added `HeadSpecTest` and toggle/setHead service tests (49 tests total).

## 2.0.1

* Fixed style bleed from title suffix placeholders: `%customtitles_suffix%` and `%customtitles_title%` now end with legacy `§r`, and `%customtitles_suffix_mm%` / `%customtitles_title_mm%` end with MiniMessage `<reset>`. A bold title (for example `<bold>биба</bold>`) no longer makes the rest of the chat message bold.
* Placeholder outputs without an active title stay empty (no reset appended).
* Head icons only apply player profiles that already have textures (online player profiles). Untextured `self`/name heads stay plain player heads, so opening the menu no longer triggers asynchronous Mojang session-server lookups and `Couldn't look up profile properties ... Read timed out` warnings on offline-mode servers.

## 2.0.0

First release as **CustomTitles** (rewrite of Titles 1.0.0).

* **Own PlaceholderAPI expansion** `customtitles`: `%customtitles_suffix%`, `%customtitles_suffix_mm%`, `%customtitles_title%`, `%customtitles_title_mm%`, `%customtitles_title_id%`, `%customtitles_has_title%`. Legacy `§` and MiniMessage outputs are produced from immutable snapshots and are safe for TAB's asynchronous refresh.
* **Removed LuckPerms integration.** CustomTitles no longer reads or writes LuckPerms suffix nodes; the old `/titles setup` command is gone. Nested PlaceholderAPI placeholders inside title text (for example `%oraxen_heart%`) are resolved once with a recursion guard, and MiniMessage font tags/glyph characters are preserved for Oraxen custom suffixes.
* **Ownership fix.** Only titles explicitly granted to a player are listed in the menu and can be equipped; the check is enforced again server-side on click, in commands and for placeholders. Titles missing from the catalogue and stale active ids are cleaned on load/reload.
* **Granular permissions.** `customtitles.use`, `customtitles.admin` (children) and `customtitles.command.help|open|create|delete|list|info|grant|revoke|reload|debug`. Tab completion filters by permission.
* **Storage and lifecycle fixes.** Immutable store snapshots, a single daemon writer per file with coalesced snapshots and atomic temp-file replacement with retry, flush on disable, no unsynchronized async writes; deleting a title cascades through ownership/active state, revoking an active title clears it, creating a title assigns the next `order`, offline/online name resolution is remembered, reload re-reads config/messages/titles and re-validates data, stale active titles are cleared on join.
* **Localization and config.** `config-version: 1`, English and Russian `messages.yml` with per-player locale, all menu item texts moved into messages, `enabled`, `default-head` actually applied, `placeholders.leading-space`, `placeholders.resolve-nested`, async GitHub update check.
* **Migration.** `players.yml` and `titles.yml` are copied from `plugins/Titles/` on first start when the new files do not exist. The root `/grant titul` command was removed; use `/titles grant`.
* **Command and GUI fixes.** `/titles open <player>` keeps its admin behaviour with its own permission; menu clicks are validated against live ownership; titles are sorted/paged from current data; unknown material/head values fall back safely.
* **Tests.** 42 JUnit 5 tests covering ids, sorting, paging, text parsing, config, atomic writes/writer coalescing, stores, legacy migration, service ownership/cascade logic and placeholder formatting.
