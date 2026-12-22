package dev.serverdev.customtitles.gui;

import java.util.UUID;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import dev.serverdev.customtitles.domain.TitleSort;

/** State of an open title menu. The menu is identified by this holder, never by its title. */
public final class TitlesHolder implements InventoryHolder {

    private final UUID owner;
    private final String ownerName;
    private TitleSort sort;
    private int page = 1;
    private Inventory inventory;

    public TitlesHolder(UUID owner, String ownerName, TitleSort sort) {
        this.owner = owner;
        this.ownerName = ownerName;
        this.sort = sort;
    }

    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    public TitleSort sort() {
        return sort;
    }

    public void sort(TitleSort newSort) {
        this.sort = newSort;
    }

    public int page() {
        return page;
    }

    public void page(int newPage) {
        this.page = newPage;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void inventory(Inventory inv) {
        this.inventory = inv;
    }
}
