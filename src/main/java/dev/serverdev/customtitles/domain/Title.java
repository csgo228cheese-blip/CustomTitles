package dev.serverdev.customtitles.domain;

import java.util.List;

/**
 * Title data without Bukkit dependencies.
 * {@code display} is MiniMessage or {@code &}-codes. {@code head} is self | <player> | material:<MATERIAL>,
 * or {@code null} when the configured default head should be used.
 */
public record Title(String id, String display, List<String> lore, String head, boolean custom, int order) {

    public Title {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id is required");
        }
        display = display == null || display.isBlank() ? id : display;
        lore = lore == null ? List.of() : List.copyOf(lore);
        head = head == null || head.isBlank() ? null : head.trim();
    }
}
