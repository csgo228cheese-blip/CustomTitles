package dev.serverdev.customtitles.gui;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import dev.serverdev.customtitles.CustomTitlesPlugin;
import dev.serverdev.customtitles.domain.HeadSpec;
import dev.serverdev.customtitles.domain.PageSlice;
import dev.serverdev.customtitles.domain.Title;
import dev.serverdev.customtitles.domain.TitleSort;
import dev.serverdev.customtitles.service.TitleService;
import dev.serverdev.customtitles.text.Text;

/** Renders and handles clicks of the title menu. Only titles owned by the menu owner are shown. */
public final class TitlesMenu {

    private static final int SIZE = 54;
    private static final List<Integer> HEAD_SLOTS = List.of(
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43);
    private static final List<Integer> CORNER_SLOTS = List.of(0, 8, 45, 53);
    private static final List<Integer> EDGE_SLOTS = List.of(9, 18, 27, 36, 17, 26, 35, 44);
    private static final int SLOT_CLEAR = 46;
    private static final int SLOT_PREV = 48;
    private static final int SLOT_SORT = 49;
    private static final int SLOT_NEXT = 50;

    private final CustomTitlesPlugin plugin;

    public TitlesMenu(CustomTitlesPlugin plugin) {
        this.plugin = plugin;
    }

    public int pageSize() {
        return HEAD_SLOTS.size();
    }

    public void open(Player viewer) {
        TitlesHolder holder = new TitlesHolder(viewer.getUniqueId(), viewer.getName(), plugin.config().sortDefault());
        Inventory inventory = Bukkit.createInventory(
                holder, SIZE, plugin.messages().raw(viewer, "menu.title", Map.of("nick", viewer.getName())));
        holder.inventory(inventory);
        render(holder, viewer);
        viewer.openInventory(inventory);
    }

    public void render(TitlesHolder holder, Player viewer) {
        Inventory inventory = holder.getInventory();
        for (int slot = 0; slot < SIZE; slot++) {
            inventory.setItem(slot, null);
        }
        ItemStack corner = glass(Material.GREEN_STAINED_GLASS_PANE);
        ItemStack edge = glass(Material.BLACK_STAINED_GLASS_PANE);
        for (int slot : CORNER_SLOTS) {
            inventory.setItem(slot, corner);
        }
        for (int slot : EDGE_SLOTS) {
            inventory.setItem(slot, edge);
        }

        List<Title> sorted = holder.sort().sorted(plugin.service().ownedTitles(holder.owner()));
        int total = sorted.size();
        int page = PageSlice.clampPage(holder.page(), total, pageSize());
        holder.page(page);
        List<Title> pageItems = PageSlice.slice(sorted, page, pageSize());
        Title active = plugin.service().activeTitle(holder.owner());
        String activeId = active == null ? null : active.id();
        for (int index = 0; index < pageItems.size(); index++) {
            Title title = pageItems.get(index);
            inventory.setItem(HEAD_SLOTS.get(index), head(viewer, title, title.id().equals(activeId)));
        }

        inventory.setItem(SLOT_CLEAR, clearItem(viewer));
        inventory.setItem(SLOT_SORT, sortItem(viewer, holder.sort(), total));
        if (PageSlice.hasPrev(page)) {
            inventory.setItem(SLOT_PREV, named(Material.GRAY_DYE,
                    plugin.messages().raw(viewer, "menu.prev.name"),
                    List.of(plugin.messages().raw(viewer, "menu.prev.lore"))));
        }
        if (PageSlice.hasNext(page, total, pageSize())) {
            inventory.setItem(SLOT_NEXT, named(Material.YELLOW_DYE,
                    plugin.messages().raw(viewer, "menu.next.name"),
                    List.of(plugin.messages().raw(viewer, "menu.next.lore"))));
        }
    }

    public void handleClick(TitlesHolder holder, Player player, int slot) {
        if (!plugin.config().enabled() || !holder.owner().equals(player.getUniqueId())) {
            return;
        }
        TitleService service = plugin.service();
        List<Title> sorted = holder.sort().sorted(service.ownedTitles(holder.owner()));
        int total = sorted.size();
        int page = PageSlice.clampPage(holder.page(), total, pageSize());
        boolean handled = false;

        int index = HEAD_SLOTS.indexOf(slot);
        if (index >= 0) {
            List<Title> pageItems = PageSlice.slice(sorted, page, pageSize());
            if (index < pageItems.size()) {
                activate(player, pageItems.get(index));
                handled = true;
            }
        } else if (slot == SLOT_CLEAR) {
            clearActive(player);
            handled = true;
        } else if (slot == SLOT_SORT) {
            holder.sort(holder.sort().next());
            handled = true;
        } else if (slot == SLOT_PREV && PageSlice.hasPrev(page)) {
            holder.page(page - 1);
            handled = true;
        } else if (slot == SLOT_NEXT && PageSlice.hasNext(page, total, pageSize())) {
            holder.page(page + 1);
            handled = true;
        }

        if (handled) {
            render(holder, player);
        }
    }

    private void activate(Player player, Title title) {
        TitleService.ToggleResult result = plugin.service().toggle(player.getUniqueId(), title.id());
        switch (result.status()) {
            case SELECTED -> plugin.messages().send(player, "command.selected", Map.of("id", title.id()));
            case CLEARED -> plugin.messages().send(player, "command.cleared");
            case NOT_OWNED -> plugin.messages().send(player, "command.not-owned");
            case TITLE_NOT_FOUND -> plugin.messages().send(player, "command.title-not-found", Map.of("id", title.id()));
        }
    }

    private void clearActive(Player player) {
        plugin.service().clearActive(player.getUniqueId());
        plugin.messages().send(player, "command.cleared");
    }

    private ItemStack glass(Material material) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(" "));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack named(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Only applies a profile that already has textures. An unresolved skull profile makes Paper
     * request the Mojang session server asynchronously when the item meta is applied, which logs
     * timeouts on offline-mode servers. Untextured heads stay plain player heads.
     */
    private void setTexturedProfile(SkullMeta skull, PlayerProfile profile) {
        if (profile != null && profile.hasTextures()) {
            skull.setPlayerProfile(profile);
        }
    }

    /** Applies a self-contained texture property; no Mojang lookup is involved. */
    private void setTextureProfile(SkullMeta skull, HeadSpec spec) {
        String value = HeadSpec.isValidTexture(spec.value()) ? HeadSpec.textureValue(spec.value()) : null;
        if (value == null) {
            return;
        }
        UUID profileId = UUID.nameUUIDFromBytes(("CustomTitles:" + value).getBytes(StandardCharsets.UTF_8));
        PlayerProfile profile = Bukkit.createProfile(profileId);
        profile.setProperty(new ProfileProperty("textures", value, spec.signature()));
        if (profile.hasTextures()) {
            skull.setPlayerProfile(profile);
        }
    }

    private ItemStack clearItem(Player viewer) {
        List<Component> lore = plugin.messages().getStringListComponents(viewer, "menu.clear.lore");
        return named(Material.RED_DYE, plugin.messages().raw(viewer, "menu.clear.name"), lore);
    }

    private ItemStack sortItem(Player viewer, TitleSort current, int count) {
        List<Component> lore = new ArrayList<>();
        lore.add(plugin.messages().raw(viewer, "menu.sort.header"));
        for (TitleSort mode : TitleSort.values()) {
            Component label = plugin.messages().raw(viewer, "menu.sort." + mode.name().toLowerCase(Locale.ROOT));
            String key = mode == current ? "menu.sort.selected" : "menu.sort.option";
            lore.add(plugin.messages().raw(viewer, key, Map.of(), Map.of("label", label)));
        }
        lore.add(Component.empty());
        lore.add(plugin.messages().raw(viewer, "menu.sort.count", Map.of("count", String.valueOf(count))));
        return named(Material.HOPPER, plugin.messages().raw(viewer, "menu.sort.name"), lore);
    }

    private ItemStack head(Player viewer, Title title, boolean active) {
        String rawHead = title.head() == null ? plugin.config().defaultHead() : title.head();
        HeadSpec spec = HeadSpec.parse(rawHead).orElse(null);
        Material material = Material.PLAYER_HEAD;
        if (spec != null && spec.kind() == HeadSpec.Kind.MATERIAL) {
            Material parsed = Material.matchMaterial(spec.value());
            if (parsed != null && parsed.isItem()) {
                material = parsed;
            }
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof SkullMeta skull && spec != null) {
            switch (spec.kind()) {
                case SELF -> setTexturedProfile(skull, viewer.getPlayerProfile());
                case PLAYER -> {
                    Player online = Bukkit.getPlayerExact(spec.value());
                    if (online != null) {
                        setTexturedProfile(skull, online.getPlayerProfile());
                    }
                }
                case TEXTURE -> setTextureProfile(skull, spec);
                case MATERIAL -> {
                    // A material icon has no skull profile.
                }
            }
        }
        meta.displayName(Text.parse(title.display()));
        List<Component> lore = new ArrayList<>();
        List<String> lines = title.lore().isEmpty() ? plugin.config().defaultLore() : title.lore();
        for (String line : lines) {
            lore.add(Text.parse(line));
        }
        if (active) {
            lore.add(Text.parse(plugin.config().activeLore()));
            if (plugin.config().glintActive()) {
                meta.setEnchantmentGlintOverride(true);
            }
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
