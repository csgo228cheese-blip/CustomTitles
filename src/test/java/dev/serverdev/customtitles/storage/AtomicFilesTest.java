package dev.serverdev.customtitles.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AtomicFilesTest {

    @TempDir
    Path dir;

    @Test
    void createsMissingDirectoriesAndReplacesFile() throws IOException {
        Path target = dir.resolve("nested").resolve("file.yml");
        AtomicFiles.write(target, "first");
        assertThat(Files.readString(target)).isEqualTo("first");
        AtomicFiles.write(target, "second");
        assertThat(Files.readString(target)).isEqualTo("second");
    }

    @Test
    void leavesNoTemporaryFilesBehind() throws IOException {
        Path target = dir.resolve("file.yml");
        AtomicFiles.write(target, "content");
        try (Stream<Path> files = Files.list(dir)) {
            List<String> names = files.map(path -> path.getFileName().toString()).toList();
            assertThat(names).containsExactly("file.yml");
        }
    }
}
