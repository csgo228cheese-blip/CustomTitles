package dev.serverdev.customtitles.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import dev.serverdev.customtitles.domain.Title;
import dev.serverdev.customtitles.domain.TitleId;
import dev.serverdev.customtitles.storage.PlayerData;
import dev.serverdev.customtitles.storage.PlayerStore;
import dev.serverdev.customtitles.storage.TitleStore;

/**
 * Owns every title/ownership mutation. Mutations run on the server thread; reads use immutable
 * store snapshots and are safe from placeholder threads.
 */
public final class TitleService {

    public enum CreateStatus { CREATED, INVALID_ID, EXISTS }

    public record CreateResult(CreateStatus status, Title title) {
    }

    public enum DeleteStatus { DELETED, NOT_FOUND }

    public record DeleteResult(DeleteStatus status, Title title, List<UUID> affected) {
    }

    public enum GrantStatus { GRANTED, ALREADY_OWNED, TITLE_NOT_FOUND }

    public enum RevokeStatus { REVOKED, NOT_OWNED, TITLE_NOT_FOUND }

    public record RevokeResult(RevokeStatus status, String titleId, boolean wasActive) {
    }

    public enum ToggleStatus { SELECTED, CLEARED, NOT_OWNED, TITLE_NOT_FOUND }

    public record ToggleResult(ToggleStatus status, Title title) {
    }

    private final TitleStore titles;
    private final PlayerStore players;
    private final Logger logger;

    public TitleService(TitleStore titles, PlayerStore players, Logger logger) {
        this.titles = Objects.requireNonNull(titles, "titles");
        this.players = Objects.requireNonNull(players, "players");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /** Drops ownership of deleted titles and clears stale active ids. Returns true when data changed. */
    public boolean validateOnLoad() {
        Map<UUID, PlayerData> cleaned = new LinkedHashMap<>();
        for (PlayerData data : players.all()) {
            Set<String> owned = new LinkedHashSet<>();
            for (String id : data.titles()) {
                if (titles.exists(id)) {
                    owned.add(id);
                }
            }
            String active = data.active();
            if (active != null && (!titles.exists(active) || !owned.contains(active))) {
                active = null;
            }
            if (!owned.equals(data.titles()) || !Objects.equals(active, data.active())) {
                cleaned.put(data.uuid(), new PlayerData(data.uuid(), data.name(), owned, active));
            }
        }
        if (cleaned.isEmpty()) {
            return false;
        }
        for (PlayerData data : cleaned.values()) {
            players.put(data);
        }
        players.save();
        logger.info("Cleaned stale title ownership for " + cleaned.size() + " player record(s)");
        return true;
    }

    public CreateResult create(String rawId, String display) {
        String id = TitleId.normalize(rawId);
        if (!TitleId.isValid(id)) {
            return new CreateResult(CreateStatus.INVALID_ID, null);
        }
        Title existing = titles.get(id);
        if (existing != null) {
            return new CreateResult(CreateStatus.EXISTS, existing);
        }
        Title created = new Title(id, display, List.of(), null, true, titles.nextOrder());
        titles.put(created);
        titles.save();
        return new CreateResult(CreateStatus.CREATED, created);
    }

    public DeleteResult delete(String rawId) {
        String id = TitleId.normalize(rawId);
        Title removed = titles.get(id);
        if (removed == null) {
            return new DeleteResult(DeleteStatus.NOT_FOUND, null, List.of());
        }
        titles.delete(id);
        titles.save();
        List<UUID> affected = new ArrayList<>();
        for (PlayerData data : players.all()) {
            if (data.owns(id) || id.equals(data.active())) {
                PlayerData updated = data.revoke(id);
                if (id.equals(updated.active())) {
                    updated = updated.withActive(null);
                }
                players.put(updated);
                affected.add(data.uuid());
            }
        }
        if (!affected.isEmpty()) {
            players.save();
        }
        return new DeleteResult(DeleteStatus.DELETED, removed, List.copyOf(affected));
    }

    public GrantStatus grant(UUID uuid, String name, String rawId) {
        String id = TitleId.normalize(rawId);
        if (titles.get(id) == null) {
            return GrantStatus.TITLE_NOT_FOUND;
        }
        PlayerData before = players.get(uuid);
        PlayerData data = players.getOrCreate(uuid, name);
        boolean renamed = before != null && !before.name().equals(data.name());
        if (data.owns(id)) {
            if (renamed) {
                players.save();
            }
            return GrantStatus.ALREADY_OWNED;
        }
        players.put(data.grant(id));
        players.save();
        return GrantStatus.GRANTED;
    }

    public RevokeResult revoke(UUID uuid, String rawId) {
        String id = TitleId.normalize(rawId);
        if (titles.get(id) == null) {
            return new RevokeResult(RevokeStatus.TITLE_NOT_FOUND, id, false);
        }
        PlayerData data = players.get(uuid);
        if (data == null || !data.owns(id)) {
            return new RevokeResult(RevokeStatus.NOT_OWNED, id, false);
        }
        boolean wasActive = id.equals(data.active());
        players.put(data.revoke(id));
        players.save();
        return new RevokeResult(RevokeStatus.REVOKED, id, wasActive);
    }

    /**
     * Equips the title, or clears it when the player clicks the already active title again.
     */
    public ToggleResult toggle(UUID uuid, String rawId) {
        String id = TitleId.normalize(rawId);
        Title title = titles.get(id);
        if (title == null) {
            return new ToggleResult(ToggleStatus.TITLE_NOT_FOUND, null);
        }
        PlayerData data = players.get(uuid);
        if (data == null || !data.owns(id)) {
            return new ToggleResult(ToggleStatus.NOT_OWNED, title);
        }
        if (id.equals(data.active())) {
            players.put(data.withActive(null));
            players.save();
            return new ToggleResult(ToggleStatus.CLEARED, title);
        }
        players.put(data.withActive(id));
        players.save();
        return new ToggleResult(ToggleStatus.SELECTED, title);
    }

    /** Updates the menu head source; {@code null} resets it to the configured default head. */
    public Title setHead(String rawId, String rawHead) {
        String id = TitleId.normalize(rawId);
        Title existing = titles.get(id);
        if (existing == null) {
            return null;
        }
        Title updated = new Title(existing.id(), existing.display(), existing.lore(), rawHead,
                existing.custom(), existing.order());
        titles.put(updated);
        titles.save();
        return updated;
    }

    public boolean clearActive(UUID uuid) {
        PlayerData data = players.get(uuid);
        if (data == null || data.active() == null) {
            return false;
        }
        players.put(data.withActive(null));
        players.save();
        return true;
    }

    /** Owned titles that still exist in the catalogue, in catalogue order. Safe from any thread. */
    public List<Title> ownedTitles(UUID uuid) {
        PlayerData data = players.get(uuid);
        if (data == null || data.titles().isEmpty()) {
            return List.of();
        }
        List<Title> owned = new ArrayList<>(data.titles().size());
        for (Title title : titles.all()) {
            if (data.owns(title.id())) {
                owned.add(title);
            }
        }
        return List.copyOf(owned);
    }

    /** Active title only when the player still owns it and it still exists. Safe from any thread. */
    public Title activeTitle(UUID uuid) {
        PlayerData data = players.get(uuid);
        if (data == null || data.active() == null || !data.owns(data.active())) {
            return null;
        }
        return titles.get(data.active());
    }

    public boolean owns(UUID uuid, String rawId) {
        PlayerData data = players.get(uuid);
        return data != null && data.owns(TitleId.normalize(rawId));
    }

    public int ownerCount(String rawId) {
        String id = TitleId.normalize(rawId);
        int count = 0;
        for (PlayerData data : players.all()) {
            if (data.owns(id)) {
                count++;
            }
        }
        return count;
    }

    public TitleStore titles() {
        return titles;
    }

    public PlayerStore players() {
        return players;
    }

    public void flush() {
        titles.flush();
        players.flush();
    }

    public void close() {
        titles.close();
        players.close();
    }
}
