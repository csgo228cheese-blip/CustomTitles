package dev.serverdev.customtitles.placeholder;

import dev.serverdev.customtitles.text.Text;

/** Pure formatting of title display text for placeholder outputs. */
public final class PlaceholderFormatter {

    private final boolean leadingSpace;

    public PlaceholderFormatter(boolean leadingSpace) {
        this.leadingSpace = leadingSpace;
    }

    public String suffixLegacy(String display) {
        return suffix(Text.legacy(Text.parse(display)));
    }

    public String suffixMini(String display) {
        return suffix(Text.mini(Text.parse(display)));
    }

    public String titleLegacy(String display) {
        return Text.legacy(Text.parse(display));
    }

    public String titleMini(String display) {
        return Text.mini(Text.parse(display));
    }

    private String suffix(String rendered) {
        if (rendered.isEmpty()) {
            return "";
        }
        return leadingSpace ? " " + rendered : rendered;
    }
}
