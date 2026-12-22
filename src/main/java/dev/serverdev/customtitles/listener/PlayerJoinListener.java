package dev.serverdev.customtitles.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import dev.serverdev.customtitles.CustomTitlesPlugin;
import dev.serverdev.customtitles.storage.PlayerData;

/** Registers the player, updates the stored name and clears a stale active title. */
public final class PlayerJoinListener implements Listener {

    private final CustomTitlesPlugin plugin;

    public PlayerJoinListener(CustomTitlesPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        PlayerData before = plugin.service().players().get(event.getPlayer().getUniqueId());
        PlayerData after = plugin.service().players().getOrCreate(
                event.getPlayer().getUniqueId(), event.getPlayer().getName());
        boolean changed = before == null || !before.name().equals(after.name());
        if (after.active() != null && plugin.service().activeTitle(after.uuid()) == null) {
            after = after.withActive(null);
            plugin.service().players().put(after);
            changed = true;
        }
        if (changed) {
            plugin.service().players().save();
        }
    }
}
