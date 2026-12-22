package dev.serverdev.customtitles.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import dev.serverdev.customtitles.domain.Title;
import dev.serverdev.customtitles.storage.PlayerData;
import dev.serverdev.customtitles.storage.PlayerStore;
import dev.serverdev.customtitles.storage.TitleStore;

class TitleServiceTest {

    private static final Logger LOGGER = Logger.getLogger("CustomTitlesTest");

    @TempDir
    Path dir;

    private TitleService service;
    private TitleStore titles;
    private PlayerStore players;

    @BeforeEach
    void setUp() {
        titles = new TitleStore(dir.resolve("titles.yml"), LOGGER);
        players = new PlayerStore(dir.resolve("players.yml"), LOGGER);
        service = new TitleService(titles, players, LOGGER);
    }

    @AfterEach
    void tearDown() {
        service.close();
    }

    @Test
    void onlyGrantedTitlesAreOwnedAndSelectable() {
        service.create("vip", "<gold>VIP</gold>");
        service.create("moder", "<green>Moder</green>");
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();

        assertThat(service.ownedTitles(alice)).isEmpty();
        assertThat(service.activeTitle(alice)).isNull();
        assertThat(service.grant(alice, "Alice", "VIP")).isEqualTo(TitleService.GrantStatus.GRANTED);
        assertThat(service.ownedTitles(alice)).extracting(Title::id).containsExactly("vip");
        assertThat(service.select(alice, "moder").status()).isEqualTo(TitleService.SelectStatus.NOT_OWNED);
        assertThat(service.activeTitle(alice)).isNull();
        assertThat(service.select(alice, "VIP").status()).isEqualTo(TitleService.SelectStatus.SELECTED);
        assertThat(service.activeTitle(alice).id()).isEqualTo("vip");

        assertThat(service.ownedTitles(bob)).isEmpty();
        assertThat(service.activeTitle(bob)).isNull();
        assertThat(service.select(bob, "vip").status()).isEqualTo(TitleService.SelectStatus.NOT_OWNED);
        assertThat(service.owns(bob, "vip")).isFalse();
    }

    @Test
    void createAssignsIncreasingOrderAndRejectsInvalidAndDuplicates() {
        TitleService.CreateResult first = service.create("FIRST", null);
        TitleService.CreateResult second = service.create("second", "<gold>Second</gold>");
        assertThat(first.status()).isEqualTo(TitleService.CreateStatus.CREATED);
        assertThat(first.title().id()).isEqualTo("first");
        assertThat(first.title().display()).isEqualTo("first");
        assertThat(first.title().custom()).isTrue();
        assertThat(first.title().head()).isNull();
        assertThat(first.title().order()).isZero();
        assertThat(second.title().order()).isEqualTo(1);

        assertThat(service.create("bad id", "x").status()).isEqualTo(TitleService.CreateStatus.INVALID_ID);
        assertThat(service.create("Second", "x").status()).isEqualTo(TitleService.CreateStatus.EXISTS);
    }

    @Test
    void deleteCascadesOwnershipAndActiveTitle() {
        service.create("alpha", null);
        service.create("beta", null);
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        service.grant(alice, "Alice", "alpha");
        service.grant(alice, "Alice", "beta");
        service.grant(bob, "Bob", "alpha");
        service.select(alice, "alpha");

        TitleService.DeleteResult result = service.delete("ALPHA");

        assertThat(result.status()).isEqualTo(TitleService.DeleteStatus.DELETED);
        assertThat(result.title().id()).isEqualTo("alpha");
        assertThat(result.affected()).containsExactlyInAnyOrder(alice, bob);
        assertThat(service.titles().get("alpha")).isNull();
        assertThat(service.ownedTitles(alice)).extracting(Title::id).containsExactly("beta");
        assertThat(service.activeTitle(alice)).isNull();
        assertThat(service.players().get(alice).active()).isNull();
        assertThat(service.ownedTitles(bob)).isEmpty();
        assertThat(service.delete("alpha").status()).isEqualTo(TitleService.DeleteStatus.NOT_FOUND);
    }

    @Test
    void revokeClearsActiveAndReportsStatuses() {
        service.create("vip", null);
        UUID alice = UUID.randomUUID();
        assertThat(service.grant(alice, "Alice", "vip")).isEqualTo(TitleService.GrantStatus.GRANTED);
        assertThat(service.grant(alice, "Alice", "vip")).isEqualTo(TitleService.GrantStatus.ALREADY_OWNED);
        assertThat(service.grant(alice, "Alice", "missing")).isEqualTo(TitleService.GrantStatus.TITLE_NOT_FOUND);
        service.select(alice, "vip");

        TitleService.RevokeResult revoked = service.revoke(alice, "vip");
        assertThat(revoked.status()).isEqualTo(TitleService.RevokeStatus.REVOKED);
        assertThat(revoked.wasActive()).isTrue();
        assertThat(service.activeTitle(alice)).isNull();
        assertThat(service.revoke(alice, "vip").status()).isEqualTo(TitleService.RevokeStatus.NOT_OWNED);
        assertThat(service.revoke(alice, "missing").status()).isEqualTo(TitleService.RevokeStatus.TITLE_NOT_FOUND);
    }

    @Test
    void clearActiveOnlyWhenSomethingIsActive() {
        service.create("vip", null);
        UUID alice = UUID.randomUUID();
        service.grant(alice, "Alice", "vip");
        assertThat(service.clearActive(alice)).isFalse();
        service.select(alice, "vip");
        assertThat(service.clearActive(alice)).isTrue();
        assertThat(service.clearActive(alice)).isFalse();
    }

    @Test
    void deleteClearsAnActiveIdEvenWhenOwnershipWasInconsistent() {
        service.create("vip", null);
        UUID alice = UUID.randomUUID();
        players.put(new PlayerData(alice, "Alice", java.util.Set.of(), "vip"));

        TitleService.DeleteResult result = service.delete("vip");

        assertThat(result.status()).isEqualTo(TitleService.DeleteStatus.DELETED);
        assertThat(result.affected()).containsExactly(alice);
        assertThat(players.get(alice).active()).isNull();
    }

    @Test
    void validateOnLoadDropsUnknownTitlesAndStaleActive() {
        service.create("vip", null);
        service.create("moder", null);
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        service.grant(alice, "Alice", "vip");
        service.select(alice, "vip");

        PlayerData bobData = new PlayerData(bob, "Bob", java.util.Set.of("vip", "ghost"), "ghost");
        players.put(bobData);

        assertThat(service.validateOnLoad()).isTrue();
        assertThat(service.ownedTitles(bob)).extracting(Title::id).containsExactly("vip");
        assertThat(service.players().get(bob).active()).isNull();
        assertThat(service.activeTitle(alice).id()).isEqualTo("vip");
        assertThat(service.validateOnLoad()).isFalse();
    }

    @Test
    void ownerCountTracksOnlyCurrentOwners() {
        service.create("vip", null);
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        assertThat(service.ownerCount("vip")).isZero();
        service.grant(alice, "Alice", "vip");
        service.grant(bob, "Bob", "vip");
        assertThat(service.ownerCount("VIP")).isEqualTo(2);
        service.revoke(bob, "vip");
        assertThat(service.ownerCount("vip")).isEqualTo(1);
    }
}
