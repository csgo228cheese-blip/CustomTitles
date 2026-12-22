package dev.serverdev.customtitles.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AtomicYamlWriterTest {

    private static final Logger LOGGER = Logger.getLogger("CustomTitlesTest");

    @TempDir
    Path dir;

    @Test
    void rapidWritesEndWithTheLatestSnapshot() throws IOException {
        Path target = dir.resolve("data.yml");
        try (AtomicYamlWriter writer = new AtomicYamlWriter(target, LOGGER)) {
            for (int i = 1; i <= 200; i++) {
                writer.write("value: " + i);
            }
            writer.flush();
            assertThat(Files.readString(target)).isEqualTo("value: 200");
        }
    }

    @Test
    void closeFlushesPendingData() throws IOException {
        Path target = dir.resolve("data.yml");
        AtomicYamlWriter writer = new AtomicYamlWriter(target, LOGGER);
        writer.write("value: 1");
        writer.write("value: 2");
        writer.close();
        assertThat(Files.readString(target)).isEqualTo("value: 2");
    }
}
