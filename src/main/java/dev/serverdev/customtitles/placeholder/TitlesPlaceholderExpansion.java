package dev.serverdev.customtitles.placeholder;

import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import dev.serverdev.customtitles.CustomTitlesPlugin;
import dev.serverdev.customtitles.config.PluginConfig;
import dev.serverdev.customtitles.domain.Title;
import dev.serverdev.customtitles.service.TitleService;

/**
 * Own PlaceholderAPI expansion for title suffixes. Reads immutable service snapshots, so TAB may
 * refresh it asynchronously. Nested placeholders (for example Oraxen glyphs) are resolved once and
 * guarded against recursion back into this expansion.
 */
public final class TitlesPlaceholderExpansion extends PlaceholderExpansion {

    private static final String IDENTIFIER = "customtitles";

    private final CustomTitlesPlugin plugin;
    private final TitleService service;
    private final Supplier<PluginConfig> config;
    private final ThreadLocal<Boolean> resolvingNested = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public TitlesPlaceholderExpansion(CustomTitlesPlugin plugin, TitleService service,
                                      Supplier<PluginConfig> config) {
        this.plugin = plugin;
        this.service = service;
        this.config = config;
    }

    @Override
    public String getIdentifier() {
        return IDENTIFIER;
    }

    @Override
    public String getAuthor() {
        return "ServerDev";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params == null) {
            return null;
        }
        String key = params.toLowerCase(Locale.ROOT);
        boolean known = switch (key) {
            case "suffix", "suffix_mm", "title", "title_mm", "title_id", "has_title" -> true;
            default -> false;
        };
        if (!known) {
            return null;
        }
        PluginConfig cfg = config.get();
        UUID uuid = player == null ? null : player.getUniqueId();
        Title title = cfg.enabled() && uuid != null ? service.activeTitle(uuid) : null;
        if ("has_title".equals(key)) {
            return title == null ? "false" : "true";
        }
        if (title == null) {
            return "";
        }
        if ("title_id".equals(key)) {
            return title.id();
        }
        String display = resolveNested(player, title.display(), cfg);
        PlaceholderFormatter formatter = new PlaceholderFormatter(cfg.placeholderLeadingSpace());
        return switch (key) {
            case "suffix" -> formatter.suffixLegacy(display);
            case "suffix_mm" -> formatter.suffixMini(display);
            case "title" -> formatter.titleLegacy(display);
            case "title_mm" -> formatter.titleMini(display);
            default -> "";
        };
    }

    private String resolveNested(OfflinePlayer player, String raw, PluginConfig cfg) {
        if (!cfg.placeholderResolveNested() || raw.indexOf('%') < 0) {
            return raw;
        }
        if (Boolean.TRUE.equals(resolvingNested.get())) {
            return raw;
        }
        resolvingNested.set(Boolean.TRUE);
        try {
            return PlaceholderAPI.setPlaceholders(player, raw);
        } catch (RuntimeException error) {
            plugin.getLogger().log(Level.FINE, "Nested placeholder resolution failed", error);
            return raw;
        } finally {
            resolvingNested.remove();
        }
    }
}
