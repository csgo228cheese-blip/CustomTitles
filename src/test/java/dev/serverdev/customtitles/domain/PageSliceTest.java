package dev.serverdev.customtitles.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PageSliceTest {

    private static List<Integer> items(int count) {
        return IntStream.rangeClosed(1, count).boxed().toList();
    }

    @Test
    void emptyListStillHasOnePage() {
        assertThat(PageSlice.pageCount(0, 28)).isEqualTo(1);
        assertThat(PageSlice.slice(List.of(), 1, 28)).isEmpty();
    }

    @Test
    void singlePageWhenFits() {
        assertThat(PageSlice.pageCount(28, 28)).isEqualTo(1);
        assertThat(PageSlice.slice(items(28), 1, 28)).hasSize(28);
        assertThat(PageSlice.hasNext(1, 28, 28)).isFalse();
    }

    @Test
    void secondPageWhenOneOver() {
        assertThat(PageSlice.pageCount(29, 28)).isEqualTo(2);
        assertThat(PageSlice.slice(items(29), 2, 28)).containsExactly(29);
        assertThat(PageSlice.hasNext(1, 29, 28)).isTrue();
        assertThat(PageSlice.hasNext(2, 29, 28)).isFalse();
    }

    @Test
    void clampsOutOfRangePage() {
        assertThat(PageSlice.clampPage(0, 10, 28)).isEqualTo(1);
        assertThat(PageSlice.clampPage(99, 10, 28)).isEqualTo(1);
        assertThat(PageSlice.slice(items(10), 5, 28)).containsExactlyElementsOf(items(10));
    }

    @Test
    void prevOnlyFromSecondPage() {
        assertThat(PageSlice.hasPrev(1)).isFalse();
        assertThat(PageSlice.hasPrev(2)).isTrue();
    }

    @Test
    void rejectsZeroPageSize() {
        assertThatThrownBy(() -> PageSlice.pageCount(1, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
