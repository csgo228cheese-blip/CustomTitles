package dev.serverdev.customtitles.config;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import dev.serverdev.customtitles.domain.TitleSort;

/** Loads config.yml with validation, safe fallbacks and config-version awareness. */
public final class ConfigLoader {

    public static final int CURRENT_CONFIG_VERSION = 1;
    private static final String DEFAULT_HEAD = "self";
    private static final List<String> DEFAULT_LORE = List.of("<gray>Click to equip this title</gray>");
    private static final String DEFAULT_ACTIVE_LORE = "<green>Active</green>";

    private ConfigLoader() {
    }

    public static PluginConfig load(File file, Logger logger) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        int version = yaml.getInt("config-version", CURRENT_CONFIG_VERSION);
        if (version > CURRENT_CONFIG_VERSION || version < 1) {
            logger.warning("Unknown config-version " + version + "; loading with v"
                    + CURRENT_CONFIG_VERSION + " semantics");
        }
        if (yaml.contains("suffix-priority") || yaml.contains("none-suffix") || yaml.contains("suffix-leading-space")) {
            logger.info("Legacy LuckPerms suffix keys in config.yml are ignored; "
                    + "use the PlaceholderAPI placeholders instead");
        }

        TitleSort sort = parseSort(yaml.getString("sort-default", "NEWEST"), logger);
        List<String> lore = yaml.getStringList("default-lore");
        if (lore.isEmpty()) {
            lore = DEFAULT_LORE;
        }
        String defaultHead = yaml.getString("default-head", DEFAULT_HEAD);
        if (defaultHead == null || defaultHead.isBlank()) {
            defaultHead = DEFAULT_HEAD;
        }
        String activeLore = yaml.getString("active-lore", DEFAULT_ACTIVE_LORE);
        if (activeLore == null || activeLore.isBlank()) {
            activeLore = DEFAULT_ACTIVE_LORE;
        }
        return new PluginConfig(
                yaml.getBoolean("enabled", true),
                defaultHead.trim(),
                List.copyOf(lore),
                activeLore,
                sort,
                yaml.getBoolean("glint-active", true),
                yaml.getBoolean("placeholders.leading-space", true),
                yaml.getBoolean("placeholders.resolve-nested", true),
                yaml.getBoolean("debug", false));
    }

    private static TitleSort parseSort(String raw, Logger logger) {
        try {
            return TitleSort.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException error) {
            logger.warning("Invalid sort-default '" + raw + "'; using NEWEST");
            return TitleSort.NEWEST;
        }
    }
}
