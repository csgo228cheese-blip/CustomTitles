package dev.serverdev.customtitles.storage;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import dev.serverdev.customtitles.domain.Title;
import dev.serverdev.customtitles.domain.TitleId;

/** Title catalogue in titles.yml. Mutations must run on the server thread; reads are lock-free snapshots. */
public final class TitleStore {

    private final Path file;
    private final Logger logger;
    private final AtomicYamlWriter writer;
    private volatile Map<String, Title> titles = Map.of();

    public TitleStore(Path file, Logger logger) {
        this.file = file;
        this.logger = logger;
        this.writer = new AtomicYamlWriter(file, logger);
        reload();
    }

    public void reload() {
        Map<String, Title> loaded = new LinkedHashMap<>();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        ConfigurationSection root = yaml.getConfigurationSection("titles");
        if (root != null) {
            for (String rawId : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(rawId);
                if (section == null) {
                    logger.warning("Skipping title without a section: " + rawId);
                    continue;
                }
                String id = TitleId.normalize(rawId);
                if (!TitleId.isValid(id)) {
                    logger.warning("Skipping title with invalid id: " + rawId);
                    continue;
                }
                if (loaded.containsKey(id)) {
                    logger.warning("Skipping duplicate title id: " + rawId);
                    continue;
                }
                boolean nested = false;
                for (String child : section.getKeys(false)) {
                    if (section.isConfigurationSection(child)) {
                        nested = true;
                        break;
                    }
                }
                if (nested) {
                    logger.warning("Skipping title with an invalid nested id: " + rawId);
                    continue;
                }
                loaded.put(id, new Title(
                        id,
                        section.getString("display", id),
                        section.getStringList("lore"),
                        section.getString("head", "self"),
                        section.getBoolean("custom", false),
                        section.getInt("order", 0)));
            }
        }
        titles = Collections.unmodifiableMap(loaded);
    }

    public Collection<Title> all() {
        return titles.values();
    }

    public Title get(String rawId) {
        return titles.get(TitleId.normalize(rawId));
    }

    public boolean exists(String rawId) {
        return titles.containsKey(TitleId.normalize(rawId));
    }

    public void put(Title title) {
        String id = TitleId.normalize(title.id());
        Title normalized = id.equals(title.id()) ? title
                : new Title(id, title.display(), title.lore(), title.head(), title.custom(), title.order());
        Map<String, Title> copy = new LinkedHashMap<>(titles);
        copy.put(id, normalized);
        titles = Collections.unmodifiableMap(copy);
    }

    public boolean delete(String rawId) {
        String id = TitleId.normalize(rawId);
        if (!titles.containsKey(id)) {
            return false;
        }
        Map<String, Title> copy = new LinkedHashMap<>(titles);
        copy.remove(id);
        titles = Collections.unmodifiableMap(copy);
        return true;
    }

    /** Next sort order for a command-created title (max + 1, starting at 0). */
    public int nextOrder() {
        int max = Integer.MIN_VALUE;
        for (Title title : titles.values()) {
            max = Math.max(max, title.order());
        }
        if (max == Integer.MIN_VALUE) {
            return 0;
        }
        return max == Integer.MAX_VALUE ? Integer.MAX_VALUE : max + 1;
    }

    public void save() {
        writer.write(serialize());
    }

    String serialize() {
        YamlConfiguration yaml = new YamlConfiguration();
        if (titles.isEmpty()) {
            yaml.set("titles", new LinkedHashMap<String, Object>());
            return yaml.saveToString();
        }
        for (Title title : titles.values()) {
            String path = "titles." + title.id() + ".";
            yaml.set(path + "display", title.display());
            yaml.set(path + "lore", title.lore());
            if (title.head() != null) {
                yaml.set(path + "head", title.head());
            }
            yaml.set(path + "custom", title.custom());
            yaml.set(path + "order", title.order());
        }
        return yaml.saveToString();
    }

    public void flush() {
        writer.flush();
    }

    public void close() {
        writer.close();
    }
}
