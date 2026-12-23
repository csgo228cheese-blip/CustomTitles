package dev.serverdev.customtitles.placeholder;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PlaceholderFormatterTest {

    @Test
    void legacySuffixHonoursLeadingSpaceAndEndsWithReset() {
        PlaceholderFormatter spaced = new PlaceholderFormatter(true);
        PlaceholderFormatter compact = new PlaceholderFormatter(false);
        assertThat(spaced.suffixLegacy("<gold>VIP</gold>")).isEqualTo(" §6VIP§r");
        assertThat(compact.suffixLegacy("<gold>VIP</gold>")).isEqualTo("§6VIP§r");
        assertThat(spaced.titleLegacy("<gold>VIP</gold>")).isEqualTo("§6VIP§r");
    }

    @Test
    void boldTitleDoesNotBleedIntoFollowingText() {
        PlaceholderFormatter formatter = new PlaceholderFormatter(true);
        String legacy = formatter.suffixLegacy("<bold>биба</bold>");
        assertThat(legacy).startsWith(" §lбиба");
        assertThat(legacy).endsWith("§r");
        String mini = formatter.suffixMini("<bold>биба</bold>");
        assertThat(mini).contains("биба");
        assertThat(mini).endsWith("<reset>");
    }

    @Test
    void miniOutputKeepsOraxenFontAndGlyphCharacters() {
        PlaceholderFormatter formatter = new PlaceholderFormatter(true);
        String suffixed = formatter.suffixMini("<font:oraxen:default>VIP</font>");
        assertThat(suffixed).startsWith(" ");
        assertThat(suffixed).contains("font:oraxen:default").contains("VIP").endsWith("<reset>");
        assertThat(formatter.titleLegacy("VIP\uE001")).contains("VIP\uE001").endsWith("§r");
    }

    @Test
    void resetTagIsValidMiniMessage() {
        assertThat(dev.serverdev.customtitles.text.Text.legacy(
                dev.serverdev.customtitles.text.Text.parse("<bold>X</bold><reset>Y"))).isEqualTo("§lX§rY");
    }
}
