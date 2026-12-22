package dev.serverdev.customtitles.placeholder;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PlaceholderFormatterTest {

    @Test
    void legacySuffixHonoursLeadingSpace() {
        PlaceholderFormatter spaced = new PlaceholderFormatter(true);
        PlaceholderFormatter compact = new PlaceholderFormatter(false);
        assertThat(spaced.suffixLegacy("<gold>VIP</gold>")).isEqualTo(" §6VIP");
        assertThat(compact.suffixLegacy("<gold>VIP</gold>")).isEqualTo("§6VIP");
        assertThat(spaced.titleLegacy("<gold>VIP</gold>")).isEqualTo("§6VIP");
    }

    @Test
    void miniOutputKeepsOraxenFontAndGlyphCharacters() {
        PlaceholderFormatter formatter = new PlaceholderFormatter(true);
        String suffixed = formatter.suffixMini("<font:oraxen:default>VIP</font>");
        assertThat(suffixed).startsWith(" ");
        assertThat(suffixed).contains("font:oraxen:default").contains("VIP");
        assertThat(formatter.titleLegacy("VIP\uE001")).contains("VIP\uE001");
    }
}
