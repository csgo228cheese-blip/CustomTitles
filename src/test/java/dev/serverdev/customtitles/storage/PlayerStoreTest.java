package dev.serverdev.customtitles.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlayerStoreTest {

    private static final Logger LOGGER = Logger.getLogger("CustomTitlesTest");

    @TempDir
    Path dir;

    @Test
    void loadsValidRecordsAndNormalizesIds() throws IOException {
        Path file = dir.resolve("players.yml");
        UUID uuid = UUID.fromString("11111111-1111-1111-1111-111111111111");
        Files.writeString(file, """
                players:
                  11111111-1111-1111-1111-111111111111:
                    name: Alice
                    titles: [VIP, "bad id"]
                    active: VIP
                  not-a-uuid:
                    name: Broken
                """);
        PlayerStore store = new PlayerStore(file, LOGGER);
        try {
            assertThat(store.all()).hasSize(1);
            PlayerData data = store.get(uuid);
            assertThat(data.name()).isEqualTo("Alice");
            assertThat(data.titles()).containsExactly("vip");
            assertThat(data.active()).isEqualTo("vip");
            assertThat(store.get(null)).isNull();
        } finally {
            store.close();
        }
    }

    @Test
    void getOrCreateRenamesAndSaveRoundTrips() throws IOException {
        Path file = dir.resolve("players.yml");
        UUID uuid = UUID.randomUUID();
        PlayerStore store = new PlayerStore(file, LOGGER);
        try {
            PlayerData created = store.getOrCreate(uuid, "Alice");
            assertThat(created.name()).isEqualTo("Alice");
            assertThat(created.titles()).isEmpty();
            PlayerData renamed = store.getOrCreate(uuid, "Alicia");
            assertThat(renamed.name()).isEqualTo("Alicia");
            store.put(renamed.grant("vip").withActive("vip"));
            store.save();
            store.flush();
        } finally {
            store.close();
        }
        PlayerStore reloaded = new PlayerStore(file, LOGGER);
        try {
            PlayerData data = reloaded.get(uuid);
            assertThat(data).isNotNull();
            assertThat(data.name()).isEqualTo("Alicia");
            assertThat(data.titles()).containsExactly("vip");
            assertThat(data.active()).isEqualTo("vip");
        } finally {
            reloaded.close();
        }
    }

    @Test
    void revokeAlsoClearsActiveTitle() {
        UUID uuid = UUID.randomUUID();
        PlayerData data = new PlayerData(uuid, "Alice", Set.of("vip", "moder"), "vip");
        PlayerData revoked = data.revoke("vip");
        assertThat(revoked.titles()).containsExactly("moder");
        assertThat(revoked.active()).isNull();
        assertThat(data.revoke("other")).isSameAs(data);
    }
}
