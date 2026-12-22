package dev.serverdev.customtitles.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import dev.serverdev.customtitles.CustomTitlesPlugin;

/** Cancels item movement in the title menu and routes top-inventory clicks to the menu. */
public final class MenuListener implements Listener {

    private final CustomTitlesPlugin plugin;

    public MenuListener(CustomTitlesPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof TitlesHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null
                || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }
        plugin.menu().handleClick(holder, player, event.getRawSlot());
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof TitlesHolder) {
            event.setCancelled(true);
        }
    }
}
