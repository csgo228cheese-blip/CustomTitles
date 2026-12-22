package dev.serverdev.customtitles.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class TitleSortTest {

    private static Title title(String id, int order, boolean custom) {
        return new Title(id, id, List.of(), "self", custom, order);
    }

    private final List<Title> titles = List.of(
            title("old", 1, false),
            title("new", 9, false),
            title("custom", 5, true));

    @Test
    void newestOrdersByOrderDescending() {
        assertThat(TitleSort.NEWEST.sorted(titles)).extracting(Title::id).containsExactly("new", "custom", "old");
    }

    @Test
    void oldestOrdersByOrderAscending() {
        assertThat(TitleSort.OLDEST.sorted(titles)).extracting(Title::id).containsExactly("old", "custom", "new");
    }

    @Test
    void customPutsCustomFirstThenNewest() {
        assertThat(TitleSort.CUSTOM.sorted(titles)).extracting(Title::id).containsExactly("custom", "new", "old");
    }

    @Test
    void nextCyclesAllModes() {
        assertThat(TitleSort.NEWEST.next()).isEqualTo(TitleSort.OLDEST);
        assertThat(TitleSort.OLDEST.next()).isEqualTo(TitleSort.CUSTOM);
        assertThat(TitleSort.CUSTOM.next()).isEqualTo(TitleSort.NEWEST);
    }
}
