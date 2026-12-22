package dev.serverdev.customtitles.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import dev.serverdev.customtitles.domain.TitleSort;

class ConfigLoaderTest {

    private static final Logger LOGGER = Logger.getLogger("CustomTitlesTest");

    @TempDir
    Path dir;

    @Test
    void loadsDefaultsFromEmptyFile() throws IOException {
        Path file = dir.resolve("config.yml");
        Files.writeString(file, "");
        PluginConfig config = ConfigLoader.load(file.toFile(), LOGGER);
        assertThat(config.enabled()).isTrue();
        assertThat(config.defaultHead()).isEqualTo("self");
        assertThat(config.defaultLore()).isNotEmpty();
        assertThat(config.sortDefault()).isEqualTo(TitleSort.NEWEST);
        assertThat(config.glintActive()).isTrue();
        assertThat(config.placeholderLeadingSpace()).isTrue();
        assertThat(config.placeholderResolveNested()).isTrue();
        assertThat(config.debug()).isFalse();
    }

    @Test
    void loadsCustomValues() throws IOException {
        Path file = dir.resolve("config.yml");
        Files.writeString(file, """
                config-version: 1
                enabled: false
                default-head: material:GOLD_INGOT
                default-lore:
                  - '<gray>Line</gray>'
                active-lore: '<yellow>In use</yellow>'
                sort-default: OLDEST
                glint-active: false
                placeholders:
                  leading-space: false
                  resolve-nested: false
                debug: true
                """);
        PluginConfig config = ConfigLoader.load(file.toFile(), LOGGER);
        assertThat(config.enabled()).isFalse();
        assertThat(config.defaultHead()).isEqualTo("material:GOLD_INGOT");
        assertThat(config.defaultLore()).containsExactly("<gray>Line</gray>");
        assertThat(config.activeLore()).isEqualTo("<yellow>In use</yellow>");
        assertThat(config.sortDefault()).isEqualTo(TitleSort.OLDEST);
        assertThat(config.glintActive()).isFalse();
        assertThat(config.placeholderLeadingSpace()).isFalse();
        assertThat(config.placeholderResolveNested()).isFalse();
        assertThat(config.debug()).isTrue();
    }

    @Test
    void fallsBackOnInvalidSortAndLegacyLuckPermsKeys() throws IOException {
        Path file = dir.resolve("config.yml");
        Files.writeString(file, """
                sort-default: nonsense
                suffix-priority: 10000
                none-suffix: ' '
                """);
        PluginConfig config = ConfigLoader.load(file.toFile(), LOGGER);
        assertThat(config.sortDefault()).isEqualTo(TitleSort.NEWEST);
    }
}
