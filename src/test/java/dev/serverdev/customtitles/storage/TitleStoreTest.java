package dev.serverdev.customtitles.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import dev.serverdev.customtitles.domain.Title;

class TitleStoreTest {

    private static final Logger LOGGER = Logger.getLogger("CustomTitlesTest");

    @TempDir
    Path dir;

    @Test
    void loadsNormalizesAndSkipsInvalidAndDuplicateIds() throws IOException {
        Path file = dir.resolve("titles.yml");
        Files.writeString(file, """
                titles:
                  VIP:
                    display: '<gold>VIP</gold>'
                    order: 5
                  bad.id:
                    display: 'Broken'
                  vip:
                    display: 'Duplicate'
                  "биба":
                    display: '<bold>биба</bold>'
                """);
        TitleStore store = new TitleStore(file, LOGGER);
        try {
            assertThat(store.all()).extracting(Title::id).containsExactly("vip", "биба");
            assertThat(store.get("VIP")).isNotNull();
            assertThat(store.get("VIP").display()).isEqualTo("<gold>VIP</gold>");
            assertThat(store.get("VIP").order()).isEqualTo(5);
            assertThat(store.get("missing")).isNull();
            assertThat(store.exists("БИБА")).isTrue();
        } finally {
            store.close();
        }
    }

    @Test
    void nextOrderAndSaveRoundTrip() throws IOException {
        Path file = dir.resolve("titles.yml");
        TitleStore store = new TitleStore(file, LOGGER);
        try {
            assertThat(store.nextOrder()).isZero();
            store.put(new Title("first", "<gold>First</gold>", List.of("<gray>lore</gray>"), null, true, 0));
            assertThat(store.nextOrder()).isEqualTo(1);
            store.put(new Title("SECOND", "Second", List.of(), "material:GOLD_INGOT", false, 7));
            assertThat(store.get("second").id()).isEqualTo("second");
            assertThat(store.nextOrder()).isEqualTo(8);
            assertThat(store.delete("first")).isTrue();
            assertThat(store.delete("first")).isFalse();
            store.save();
            store.flush();
        } finally {
            store.close();
        }
        TitleStore reloaded = new TitleStore(file, LOGGER);
        try {
            assertThat(reloaded.all()).extracting(Title::id).containsExactly("second");
            Title second = reloaded.get("second");
            assertThat(second.display()).isEqualTo("Second");
            assertThat(second.head()).isEqualTo("material:GOLD_INGOT");
            assertThat(second.order()).isEqualTo(7);
            assertThat(second.custom()).isFalse();
        } finally {
            reloaded.close();
        }
    }
}
