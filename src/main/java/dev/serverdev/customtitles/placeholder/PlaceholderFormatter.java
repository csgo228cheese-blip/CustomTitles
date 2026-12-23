package dev.serverdev.customtitles.placeholder;

import dev.serverdev.customtitles.text.Text;

/** Pure formatting of title display text for placeholder outputs. */
public final class PlaceholderFormatter {

    private static final String LEGACY_RESET = "§r";
    private static final String MINI_RESET = "<reset>";

    private final boolean leadingSpace;

    public PlaceholderFormatter(boolean leadingSpace) {
        this.leadingSpace = leadingSpace;
    }

    /**
     * Legacy output ends with {@code §r}: the title's style (for example bold) must not bleed into
     * the rest of the chat line, scoreboard line or tab entry that inserted the suffix.
     */
    public String suffixLegacy(String display) {
        return suffix(renderedLegacy(display));
    }

    /** MiniMessage output ends with {@code <reset>} for the same no-bleed guarantee. */
    public String suffixMini(String display) {
        return suffix(renderedMini(display));
    }

    public String titleLegacy(String display) {
        return renderedLegacy(display);
    }

    public String titleMini(String display) {
        return renderedMini(display);
    }

    private String renderedLegacy(String display) {
        String rendered = Text.legacy(Text.parse(display));
        return rendered.isEmpty() ? "" : rendered + LEGACY_RESET;
    }

    private String renderedMini(String display) {
        String rendered = Text.mini(Text.parse(display));
        return rendered.isEmpty() ? "" : rendered + MINI_RESET;
    }

    private String suffix(String rendered) {
        if (rendered.isEmpty()) {
            return "";
        }
        return leadingSpace ? " " + rendered : rendered;
    }
}
