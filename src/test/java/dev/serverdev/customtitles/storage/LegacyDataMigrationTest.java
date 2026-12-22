package dev.serverdev.customtitles.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LegacyDataMigrationTest {

    private static final Logger LOGGER = Logger.getLogger("CustomTitlesTest");

    @TempDir
    Path dir;

    @Test
    void copiesOnlyMissingDataFiles() throws IOException {
        Path legacy = dir.resolve("Titles");
        Path target = dir.resolve("CustomTitles");
        Files.createDirectories(legacy);
        Files.createDirectories(target);
        Files.writeString(legacy.resolve("players.yml"), "legacy-players");
        Files.writeString(legacy.resolve("titles.yml"), "legacy-titles");
        Files.writeString(legacy.resolve("config.yml"), "legacy-config");
        Files.writeString(target.resolve("players.yml"), "existing-players");

        boolean copied = LegacyDataMigration.migrate(legacy, target, LOGGER);

        assertThat(copied).isTrue();
        assertThat(Files.readString(target.resolve("players.yml"))).isEqualTo("existing-players");
        assertThat(Files.readString(target.resolve("titles.yml"))).isEqualTo("legacy-titles");
        assertThat(target.resolve("config.yml")).doesNotExist();
    }

    @Test
    void missingLegacyFolderIsIgnored() {
        assertThat(LegacyDataMigration.migrate(dir.resolve("missing"), dir.resolve("target"), LOGGER)).isFalse();
        assertThat(LegacyDataMigration.migrate(null, dir.resolve("target"), LOGGER)).isFalse();
    }
}
