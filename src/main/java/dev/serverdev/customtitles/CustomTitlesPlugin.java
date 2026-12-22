package dev.serverdev.customtitles;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import dev.serverdev.customtitles.command.TitlesCommand;
import dev.serverdev.customtitles.config.ConfigLoader;
import dev.serverdev.customtitles.config.Messages;
import dev.serverdev.customtitles.config.PluginConfig;
import dev.serverdev.customtitles.diag.UpdateChecker;
import dev.serverdev.customtitles.gui.MenuListener;
import dev.serverdev.customtitles.gui.TitlesMenu;
import dev.serverdev.customtitles.listener.PlayerJoinListener;
import dev.serverdev.customtitles.placeholder.TitlesPlaceholderExpansion;
import dev.serverdev.customtitles.service.TitleService;
import dev.serverdev.customtitles.storage.LegacyDataMigration;
import dev.serverdev.customtitles.storage.PlayerData;
import dev.serverdev.customtitles.storage.PlayerStore;
import dev.serverdev.customtitles.storage.TitleStore;

/** Entry point: owns services, wiring and lifecycle. */
public final class CustomTitlesPlugin extends JavaPlugin {

    public record Target(UUID uuid, String name) {
    }

    private PluginConfig config;
    private Messages messages;
    private TitleService service;
    private TitlesMenu menu;
    private TitlesPlaceholderExpansion expansion;
    private volatile boolean debug;

    @Override
    public void onEnable() {
        Path dataFolder = getDataFolder().toPath();
        Path parent = dataFolder.getParent();
        LegacyDataMigration.migrate(parent == null ? null : parent.resolve("Titles"), dataFolder, getLogger());
        saveDefaultConfig();
        ensureResource("messages.yml");
        ensureResource("messages_ru_RU.yml");
        ensureResource("titles.yml");

        messages = Messages.load(this);
        config = ConfigLoader.load(new File(getDataFolder(), "config.yml"), getLogger());
        debug = config.debug();

        TitleStore titleStore = new TitleStore(dataFolder.resolve("titles.yml"), getLogger());
        PlayerStore playerStore = new PlayerStore(dataFolder.resolve("players.yml"), getLogger());
        service = new TitleService(titleStore, playerStore, getLogger());
        service.validateOnLoad();
        menu = new TitlesMenu(this);

        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);

        TitlesCommand command = new TitlesCommand(this);
        PluginCommand pluginCommand = getCommand("titles");
        if (pluginCommand == null) {
            getLogger().severe("Command /titles is missing from plugin.yml; disabling CustomTitles");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        pluginCommand.setExecutor(command);
        pluginCommand.setTabCompleter(command);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            expansion = new TitlesPlaceholderExpansion(this, service, this::config);
            if (!expansion.register()) {
                getLogger().warning("PlaceholderAPI rejected the customtitles expansion");
                expansion = null;
            }
        } else {
            getLogger().info("PlaceholderAPI is not installed; placeholders stay inactive");
        }

        UpdateChecker.check(this, "csgo228cheese-blip/CustomTitles");
        getLogger().info("CustomTitles " + getPluginMeta().getVersion() + " enabled: "
                + titleStore.all().size() + " titles, placeholders=" + (expansion != null ? "active" : "inactive"));
    }

    @Override
    public void onDisable() {
        if (expansion != null) {
            expansion.unregister();
            expansion = null;
        }
        if (service != null) {
            service.close();
        }
    }

    private void ensureResource(String name) {
        if (!new File(getDataFolder(), name).exists()) {
            saveResource(name, false);
        }
    }

    public void reloadAll() {
        reloadConfig();
        config = ConfigLoader.load(new File(getDataFolder(), "config.yml"), getLogger());
        debug = config.debug();
        messages = Messages.load(this);
        if (service != null) {
            service.titles().reload();
            service.validateOnLoad();
        }
    }

    /** Resolves an online, remembered or offline player without blocking the server thread. */
    public Target resolveTarget(String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        for (PlayerData data : service.players().all()) {
            if (data.name().equalsIgnoreCase(name)) {
                return new Target(data.uuid(), data.name());
            }
        }
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return new Target(online.getUniqueId(), online.getName());
        }
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        if (cached != null) {
            return new Target(cached.getUniqueId(), cached.getName() == null ? name : cached.getName());
        }
        UUID offline = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        return new Target(offline, name);
    }

    public PluginConfig config() {
        return config;
    }

    public Messages messages() {
        return messages;
    }

    public TitleService service() {
        return service;
    }

    public TitlesMenu menu() {
        return menu;
    }

    public boolean debug() {
        return debug;
    }

    public boolean toggleDebug() {
        debug = !debug;
        return debug;
    }
}
