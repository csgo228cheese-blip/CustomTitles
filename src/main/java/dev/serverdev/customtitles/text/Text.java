package dev.serverdev.customtitles.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/**
 * Shared text parsing: MiniMessage when a tag is present, otherwise {@code &}- or {@code §}-codes.
 * Unknown input never throws; it falls back to plain text.
 */
public final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer AMPERSAND = LegacyComponentSerializer.legacyAmpersand();
    private static final LegacyComponentSerializer SECTION = LegacyComponentSerializer.legacySection();

    private Text() {
    }

    public static Component parse(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        try {
            if (raw.indexOf('<') >= 0) {
                return MINI.deserialize(raw);
            }
            if (raw.indexOf('&') >= 0) {
                return AMPERSAND.deserialize(raw);
            }
            if (raw.indexOf('§') >= 0) {
                return SECTION.deserialize(raw);
            }
            return Component.text(raw);
        } catch (RuntimeException error) {
            return Component.text(raw);
        }
    }

    /** Legacy section-sign output ({@code §}) for TAB/chat/PlaceholderAPI consumers. */
    public static String legacy(Component component) {
        return SECTION.serialize(component == null ? Component.empty() : component);
    }

    /** MiniMessage output; keeps font and glyph tags intact. */
    public static String mini(Component component) {
        return MINI.serialize(component == null ? Component.empty() : component);
    }
}
