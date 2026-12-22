package dev.serverdev.customtitles.storage;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** Immutable per-player title ownership and active title. */
public record PlayerData(UUID uuid, String name, Set<String> titles, String active) {

    public PlayerData {
        if (uuid == null) {
            throw new IllegalArgumentException("uuid is required");
        }
        name = name == null || name.isBlank() ? uuid.toString() : name;
        titles = titles == null ? Set.of() : Collections.unmodifiableSet(new LinkedHashSet<>(titles));
        active = active == null || active.isBlank() ? null : active;
    }

    public boolean owns(String titleId) {
        return titleId != null && titles.contains(titleId);
    }

    public PlayerData withName(String newName) {
        return new PlayerData(uuid, newName, titles, active);
    }

    public PlayerData grant(String titleId) {
        LinkedHashSet<String> copy = new LinkedHashSet<>(titles);
        copy.add(titleId);
        return new PlayerData(uuid, name, copy, active);
    }

    public PlayerData revoke(String titleId) {
        if (!titles.contains(titleId)) {
            return this;
        }
        LinkedHashSet<String> copy = new LinkedHashSet<>(titles);
        copy.remove(titleId);
        String nextActive = titleId.equals(active) ? null : active;
        return new PlayerData(uuid, name, copy, nextActive);
    }

    public PlayerData withActive(String titleId) {
        return new PlayerData(uuid, name, titles, titleId);
    }
}
