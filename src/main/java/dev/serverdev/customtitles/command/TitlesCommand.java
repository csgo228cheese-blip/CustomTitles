package dev.serverdev.customtitles.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import dev.serverdev.customtitles.CustomTitlesPlugin;
import dev.serverdev.customtitles.domain.HeadSpec;
import dev.serverdev.customtitles.domain.Title;
import dev.serverdev.customtitles.domain.TitleId;
import dev.serverdev.customtitles.service.TitleService;
import dev.serverdev.customtitles.text.Text;

/** Administration and menu command: {@code /titles <help|open|create|delete|list|info|grant|revoke|reload|debug>}. */
public final class TitlesCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS =
            List.of("help", "open", "create", "delete", "list", "info", "sethead", "grant", "revoke", "reload", "debug");
    private static final List<String> HEAD_SUGGESTIONS = List.of("default", "self");
    private static final String PERMISSION_PREFIX = "customtitles.command.";

    private final CustomTitlesPlugin plugin;

    public TitlesCommand(CustomTitlesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             @NotNull String[] args) {
        if (args.length == 0) {
            openSelf(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!plugin.config().enabled() && !sub.equals("help") && !sub.equals("reload") && !sub.equals("debug")) {
            plugin.messages().send(sender, "command.disabled");
            return true;
        }
        switch (sub) {
            case "help" -> {
                if (require(sender, PERMISSION_PREFIX + "help")) {
                    plugin.messages().sendList(sender, "command.help", Map.of());
                }
            }
            case "open" -> {
                if (require(sender, PERMISSION_PREFIX + "open") && requireArgs(sender, args, 2)) {
                    openOther(sender, args[1]);
                }
            }
            case "create" -> {
                if (require(sender, PERMISSION_PREFIX + "create") && requireArgs(sender, args, 2)) {
                    create(sender, args);
                }
            }
            case "delete" -> {
                if (require(sender, PERMISSION_PREFIX + "delete") && requireArgs(sender, args, 2)) {
                    delete(sender, args[1]);
                }
            }
            case "list" -> {
                if (require(sender, PERMISSION_PREFIX + "list")) {
                    list(sender);
                }
            }
            case "info" -> {
                if (require(sender, PERMISSION_PREFIX + "info") && requireArgs(sender, args, 2)) {
                    info(sender, args[1]);
                }
            }
            case "sethead" -> {
                if (require(sender, PERMISSION_PREFIX + "sethead") && requireArgs(sender, args, 3)) {
                    setHead(sender, args[1], args[2]);
                }
            }
            case "grant" -> {
                if (require(sender, PERMISSION_PREFIX + "grant") && requireArgs(sender, args, 3)) {
                    grant(sender, args[1], args[2]);
                }
            }
            case "revoke" -> {
                if (require(sender, PERMISSION_PREFIX + "revoke") && requireArgs(sender, args, 3)) {
                    revoke(sender, args[1], args[2]);
                }
            }
            case "reload" -> {
                if (require(sender, PERMISSION_PREFIX + "reload")) {
                    plugin.reloadAll();
                    plugin.messages().send(sender, "command.reloaded");
                }
            }
            case "debug" -> {
                if (require(sender, PERMISSION_PREFIX + "debug")) {
                    boolean enabled = plugin.toggleDebug();
                    plugin.messages().send(sender, enabled ? "command.debug-on" : "command.debug-off");
                }
            }
            default -> plugin.messages().send(sender, "command.unknown");
        }
        return true;
    }

    private void openSelf(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "command.players-only");
            return;
        }
        if (!require(sender, "customtitles.use")) {
            return;
        }
        if (!plugin.config().enabled()) {
            plugin.messages().send(sender, "command.disabled");
            return;
        }
        plugin.menu().open(player);
    }

    private void openOther(CommandSender sender, String name) {
        if (!plugin.config().enabled()) {
            plugin.messages().send(sender, "command.disabled");
            return;
        }
        Player target = Bukkit.getPlayerExact(name);
        if (target == null) {
            plugin.messages().send(sender, "command.player-not-found", Map.of("name", name));
            return;
        }
        plugin.menu().open(target);
        plugin.messages().send(sender, "command.open-target", Map.of("name", target.getName()));
    }

    private void create(CommandSender sender, String[] args) {
        String display = args.length > 2 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : null;
        TitleService.CreateResult result = plugin.service().create(args[1], display);
        switch (result.status()) {
            case CREATED -> plugin.messages().send(sender, "command.title-created", Map.of("id", result.title().id()));
            case EXISTS -> plugin.messages().send(sender, "command.title-exists", Map.of("id", result.title().id()));
            case INVALID_ID -> plugin.messages().send(sender, "command.bad-id");
        }
    }

    private void delete(CommandSender sender, String rawId) {
        TitleService.DeleteResult result = plugin.service().delete(rawId);
        if (result.status() == TitleService.DeleteStatus.NOT_FOUND) {
            plugin.messages().send(sender, "command.title-not-found", Map.of("id", TitleId.normalize(rawId)));
            return;
        }
        String id = result.title().id();
        plugin.messages().send(sender, "command.title-deleted", Map.of("id", id));
        for (UUID uuid : result.affected()) {
            Player online = Bukkit.getPlayer(uuid);
            if (online != null) {
                plugin.messages().send(online, "command.deleted-received", Map.of("id", id));
            }
        }
    }

    private void list(CommandSender sender) {
        List<String> ids = plugin.service().titles().all().stream().map(Title::id).toList();
        plugin.messages().send(sender, "command.list-header", Map.of(
                "count", String.valueOf(ids.size()),
                "ids", String.join(", ", ids)));
    }

    private void info(CommandSender sender, String rawId) {
        Title title = plugin.service().titles().get(rawId);
        if (title == null) {
            plugin.messages().send(sender, "command.title-not-found", Map.of("id", TitleId.normalize(rawId)));
            return;
        }
        Map<String, String> placeholders = Map.of(
                "id", title.id(),
                "head", title.head() == null ? "default" : title.head(),
                "custom", String.valueOf(title.custom()),
                "order", String.valueOf(title.order()),
                "owners", String.valueOf(plugin.service().ownerCount(title.id())));
        Component display = Text.parse(title.display());
        plugin.messages().send(sender, "command.info", placeholders, Map.of("display", display));
    }

    private void setHead(CommandSender sender, String rawId, String rawHead) {
        String id = TitleId.normalize(rawId);
        if (plugin.service().titles().get(id) == null) {
            plugin.messages().send(sender, "command.title-not-found", Map.of("id", id));
            return;
        }
        String stored;
        if (rawHead.equalsIgnoreCase("default")) {
            stored = null;
        } else {
            HeadSpec spec = HeadSpec.parse(rawHead).orElse(null);
            if (spec == null || !validHead(spec)) {
                plugin.messages().send(sender, "command.invalid-head");
                return;
            }
            stored = rawHead.trim();
        }
        plugin.service().setHead(id, stored);
        plugin.messages().send(sender, "command.head-set",
                Map.of("id", id, "head", stored == null ? "default" : stored));
    }

    private static boolean validHead(HeadSpec spec) {
        if (spec.kind() != HeadSpec.Kind.MATERIAL) {
            return true;
        }
        Material material = Material.matchMaterial(spec.value());
        return material != null && material.isItem();
    }

    private void grant(CommandSender sender, String name, String rawId) {
        CustomTitlesPlugin.Target target = plugin.resolveTarget(name);
        String id = TitleId.normalize(rawId);
        TitleService.GrantStatus status = plugin.service().grant(target.uuid(), target.name(), id);
        switch (status) {
            case GRANTED -> {
                plugin.messages().send(sender, "command.granted", Map.of("name", target.name(), "id", id));
                Player online = Bukkit.getPlayer(target.uuid());
                if (online != null) {
                    plugin.messages().send(online, "command.granted-received", Map.of("id", id));
                }
            }
            case ALREADY_OWNED -> plugin.messages().send(sender, "command.already-owned",
                    Map.of("name", target.name(), "id", id));
            case TITLE_NOT_FOUND -> plugin.messages().send(sender, "command.title-not-found", Map.of("id", id));
        }
    }

    private void revoke(CommandSender sender, String name, String rawId) {
        CustomTitlesPlugin.Target target = plugin.resolveTarget(name);
        String id = TitleId.normalize(rawId);
        TitleService.RevokeResult result = plugin.service().revoke(target.uuid(), id);
        switch (result.status()) {
            case REVOKED -> {
                plugin.messages().send(sender, "command.revoked", Map.of("name", target.name(), "id", id));
                Player online = Bukkit.getPlayer(target.uuid());
                if (online != null) {
                    plugin.messages().send(online, "command.revoked-received", Map.of("id", id));
                }
            }
            case NOT_OWNED -> plugin.messages().send(sender, "command.target-not-owned",
                    Map.of("name", target.name(), "id", id));
            case TITLE_NOT_FOUND -> plugin.messages().send(sender, "command.title-not-found", Map.of("id", id));
        }
    }

    private boolean require(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        plugin.messages().send(sender, "command.no-permission");
        return false;
    }

    private boolean requireArgs(CommandSender sender, String[] args, int needed) {
        if (args.length >= needed) {
            return true;
        }
        plugin.messages().send(sender, "command.usage");
        return false;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> allowed = SUBCOMMANDS.stream()
                    .filter(sub -> sender.hasPermission(PERMISSION_PREFIX + sub))
                    .toList();
            return filter(allowed, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!sender.hasPermission(PERMISSION_PREFIX + sub)) {
            return List.of();
        }
        if (args.length == 2) {
            return switch (sub) {
                case "open", "grant", "revoke" -> filter(onlineNames(), args[1]);
                case "create", "delete", "info", "sethead" -> filter(titleIds(), args[1]);
                default -> List.of();
            };
        }
        if (args.length == 3 && (sub.equals("grant") || sub.equals("revoke"))) {
            return filter(titleIds(), args[2]);
        }
        if (args.length == 3 && sub.equals("sethead")) {
            List<String> options = new ArrayList<>(HEAD_SUGGESTIONS);
            options.addAll(onlineNames());
            return filter(options, args[2]);
        }
        return List.of();
    }

    private List<String> titleIds() {
        return plugin.service().titles().all().stream().map(Title::id).collect(Collectors.toList());
    }

    private List<String> onlineNames() {
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
    }

    private List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}
