package dev.serverdev.customtitles.storage;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import dev.serverdev.customtitles.domain.TitleId;

/** Title ownership and active titles in players.yml. Mutations are server-thread only; reads are lock-free. */
public final class PlayerStore {

    private final Path file;
    private final Logger logger;
    private final AtomicYamlWriter writer;
    private volatile Map<UUID, PlayerData> players = Map.of();

    public PlayerStore(Path file, Logger logger) {
        this.file = file;
        this.logger = logger;
        this.writer = new AtomicYamlWriter(file, logger);
        reload();
    }

    public void reload() {
        Map<UUID, PlayerData> loaded = new LinkedHashMap<>();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        ConfigurationSection root = yaml.getConfigurationSection("players");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(key);
                if (section == null) {
                    continue;
                }
                UUID uuid;
                try {
                    uuid = UUID.fromString(key);
                } catch (IllegalArgumentException error) {
                    logger.warning("Skipping player record with invalid UUID: " + key);
                    continue;
                }
                Set<String> owned = new LinkedHashSet<>();
                for (String raw : section.getStringList("titles")) {
                    String id = TitleId.normalize(raw);
                    if (!TitleId.isValid(id)) {
                        logger.warning("Skipping invalid title id '" + raw + "' for player " + key);
                        continue;
                    }
                    owned.add(id);
                }
                String rawActive = section.getString("active");
                String active = rawActive == null || rawActive.isBlank() ? null : TitleId.normalize(rawActive);
                if (active != null && !TitleId.isValid(active)) {
                    logger.warning("Skipping invalid active title '" + rawActive + "' for player " + key);
                    active = null;
                }
                loaded.put(uuid, new PlayerData(uuid, section.getString("name", key), owned, active));
            }
        }
        players = Collections.unmodifiableMap(loaded);
    }

    public Collection<PlayerData> all() {
        return players.values();
    }

    public PlayerData get(UUID uuid) {
        return uuid == null ? null : players.get(uuid);
    }

    public PlayerData getOrCreate(UUID uuid, String name) {
        PlayerData existing = players.get(uuid);
        if (existing != null) {
            if (name != null && !name.isBlank() && !name.equals(existing.name())) {
                PlayerData renamed = existing.withName(name);
                put(renamed);
                return renamed;
            }
            return existing;
        }
        PlayerData created = new PlayerData(uuid, name, Set.of(), null);
        put(created);
        return created;
    }

    public void put(PlayerData data) {
        Map<UUID, PlayerData> copy = new LinkedHashMap<>(players);
        copy.put(data.uuid(), data);
        players = Collections.unmodifiableMap(copy);
    }

    public void replaceAll(Map<UUID, PlayerData> replacement) {
        players = Collections.unmodifiableMap(new LinkedHashMap<>(replacement));
    }

    public void save() {
        writer.write(serialize());
    }

    String serialize() {
        YamlConfiguration yaml = new YamlConfiguration();
        List<PlayerData> sorted = players.values().stream()
                .sorted(Comparator.comparing(data -> data.uuid().toString()))
                .toList();
        if (sorted.isEmpty()) {
            yaml.set("players", new LinkedHashMap<String, Object>());
            return yaml.saveToString();
        }
        for (PlayerData data : sorted) {
            String path = "players." + data.uuid() + ".";
            yaml.set(path + "name", data.name());
            yaml.set(path + "titles", List.copyOf(data.titles()));
            if (data.active() != null) {
                yaml.set(path + "active", data.active());
            }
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
