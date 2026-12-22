package dev.serverdev.customtitles.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TitleIdTest {

    @Test
    void acceptsLatinCyrillicDigitsDashUnderscore() {
        assertThat(TitleId.isValid("vip")).isTrue();
        assertThat(TitleId.isValid("биба")).isTrue();
        assertThat(TitleId.isValid("title_1-x")).isTrue();
    }

    @Test
    void rejectsEmptySpacesAndSymbols() {
        assertThat(TitleId.isValid("")).isFalse();
        assertThat(TitleId.isValid("a b")).isFalse();
        assertThat(TitleId.isValid("a.b")).isFalse();
        assertThat(TitleId.isValid("титул!")).isFalse();
    }

    @Test
    void rejectsTooLong() {
        assertThat(TitleId.isValid("a".repeat(33))).isFalse();
        assertThat(TitleId.isValid("a".repeat(32))).isTrue();
    }

    @Test
    void normalizesTrimAndCase() {
        assertThat(TitleId.normalize("  VIP ")).isEqualTo("vip");
        assertThat(TitleId.normalize("БиБа")).isEqualTo("биба");
        assertThat(TitleId.normalize(null)).isEmpty();
    }
}
