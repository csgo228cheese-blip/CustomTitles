package dev.serverdev.customtitles.text;

import static org.assertj.core.api.Assertions.assertThat;

import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

class TextTest {

    @Test
    void parsesMiniMessageToLegacySection() {
        assertThat(Text.legacy(Text.parse("<gold>VIP</gold>"))).isEqualTo("§6VIP");
    }

    @Test
    void parsesAmpersandAndSectionCodes() {
        assertThat(Text.legacy(Text.parse("&aHello"))).isEqualTo("§aHello");
        assertThat(Text.legacy(Text.parse("§bCyan"))).isEqualTo("§bCyan");
    }

    @Test
    void keepsPlainTextAndNullSafe() {
        assertThat(Text.legacy(Text.parse("plain"))).isEqualTo("plain");
        assertThat(Text.parse(null)).isEqualTo(Component.empty());
    }

    @Test
    void miniOutputKeepsFontTagForOraxenGlyphs() {
        String rendered = Text.mini(Text.parse("<font:oraxen:default>VIP</font>"));
        assertThat(rendered).contains("font:oraxen:default");
        assertThat(rendered).contains("VIP");
    }
}
