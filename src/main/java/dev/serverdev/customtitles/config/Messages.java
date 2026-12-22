package dev.serverdev.customtitles.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** MiniMessage messages with English/Russian files and optional per-player locale. */
public final class Messages {

    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final YamlConfiguration english;
    private final YamlConfiguration russian;
    private final boolean playerLocale;
    private final boolean defaultRussian;

    private Messages(YamlConfiguration english, YamlConfiguration russian,
                     boolean playerLocale, boolean defaultRussian) {
        this.english = english;
        this.russian = russian;
        this.playerLocale = playerLocale;
        this.defaultRussian = defaultRussian;
    }

    public static Messages load(JavaPlugin plugin) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(
                new File(plugin.getDataFolder(), "config.yml"));
        boolean playerLocale = config.getBoolean("player-locale", true);
        boolean defaultRussian = "ru_RU".equalsIgnoreCase(config.getString("language", "en_EN"));
        YamlConfiguration english = loadYaml(plugin, "messages.yml");
        YamlConfiguration russian = loadYaml(plugin, "messages_ru_RU.yml");
        russian.setDefaults(english);
        return new Messages(english, russian, playerLocale, defaultRussian);
    }

    private static YamlConfiguration loadYaml(JavaPlugin plugin, String resource) {
        File file = new File(plugin.getDataFolder(), resource);
        if (!file.exists()) {
            plugin.saveResource(resource, false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        try (var in = plugin.getResource(resource)) {
            if (in != null) {
                yaml.setDefaults(YamlConfiguration.loadConfiguration(
                        new InputStreamReader(in, StandardCharsets.UTF_8)));
            }
        } catch (IOException error) {
            plugin.getLogger().warning("Could not load bundled " + resource + " defaults: " + error.getMessage());
        }
        return yaml;
    }

    private YamlConfiguration yamlFor(CommandSender sender) {
        if (playerLocale) {
            if (sender instanceof Player player && "ru".equalsIgnoreCase(player.locale().getLanguage())) {
                return russian;
            }
            return english;
        }
        return defaultRussian ? russian : english;
    }

    public Component get(CommandSender sender, String key) {
        return get(sender, key, Map.of(), Map.of());
    }

    public Component get(CommandSender sender, String key, Map<String, String> placeholders) {
        return get(sender, key, placeholders, Map.of());
    }

    public Component get(CommandSender sender, String key, Map<String, String> placeholders,
                         Map<String, Component> components) {
        YamlConfiguration yaml = yamlFor(sender);
        String raw = yaml.getString(key);
        Component body = raw == null
                ? Component.text(key)
                : miniMessage.deserialize(raw, resolvers(placeholders, components));
        String prefix = yaml.getString("prefix", "");
        if (prefix.isEmpty()) {
            return body;
        }
        return miniMessage.deserialize(prefix).append(body);
    }

    /** Message without the chat prefix, for inventory titles and item texts. */
    public Component raw(CommandSender sender, String key) {
        return raw(sender, key, Map.of(), Map.of());
    }

    public Component raw(CommandSender sender, String key, Map<String, String> placeholders) {
        return raw(sender, key, placeholders, Map.of());
    }

    public Component raw(CommandSender sender, String key, Map<String, String> placeholders,
                         Map<String, Component> components) {
        YamlConfiguration yaml = yamlFor(sender);
        String raw = yaml.getString(key);
        return raw == null
                ? Component.text(key)
                : miniMessage.deserialize(raw, resolvers(placeholders, components));
    }

    public void send(CommandSender sender, String key) {
        sender.sendMessage(get(sender, key));
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        sender.sendMessage(get(sender, key, placeholders));
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders,
                     Map<String, Component> components) {
        sender.sendMessage(get(sender, key, placeholders, components));
    }

    public List<Component> getStringListComponents(CommandSender sender, String key) {
        YamlConfiguration yaml = yamlFor(sender);
        List<Component> result = new ArrayList<>();
        for (String line : yaml.getStringList(key)) {
            result.add(miniMessage.deserialize(line));
        }
        return List.copyOf(result);
    }

    public void sendList(CommandSender sender, String key, Map<String, String> placeholders) {
        YamlConfiguration yaml = yamlFor(sender);
        String rawPrefix = yaml.getString("prefix", "");
        Component prefix = rawPrefix.isEmpty() ? Component.empty() : miniMessage.deserialize(rawPrefix);
        TagResolver[] resolvers = resolvers(placeholders, Map.of());
        for (String line : yaml.getStringList(key)) {
            sender.sendMessage(prefix.append(miniMessage.deserialize(line, resolvers)));
        }
    }

    private static TagResolver[] resolvers(Map<String, String> placeholders, Map<String, Component> components) {
        Map<String, TagResolver> resolvers = new LinkedHashMap<>();
        if (placeholders != null) {
            placeholders.forEach((name, value) -> resolvers.put(name, Placeholder.unparsed(name, value)));
        }
        if (components != null) {
            components.forEach((name, value) -> resolvers.put(name, Placeholder.component(name, value)));
        }
        return resolvers.values().toArray(TagResolver[]::new);
    }
}
