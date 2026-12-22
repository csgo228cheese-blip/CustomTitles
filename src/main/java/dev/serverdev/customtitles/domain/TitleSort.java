package dev.serverdev.customtitles.domain;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Menu sorting modes (the hopper button in the title menu). */
public enum TitleSort {

    /** Newest first: larger order first. */
    NEWEST(Comparator.comparingInt(Title::order).reversed().thenComparing(Title::id)),

    /** Oldest first: smaller order first. */
    OLDEST(Comparator.comparingInt(Title::order).thenComparing(Title::id)),

    /** Custom titles first, then newest. */
    CUSTOM(Comparator.comparing(Title::custom)
            .reversed()
            .thenComparing(Comparator.comparingInt(Title::order).reversed())
            .thenComparing(Title::id));

    private final Comparator<Title> comparator;

    TitleSort(Comparator<Title> comparator) {
        this.comparator = comparator;
    }

    public Comparator<Title> comparator() {
        return comparator;
    }

    public List<Title> sorted(Collection<Title> titles) {
        return titles.stream().sorted(comparator).toList();
    }

    public TitleSort next() {
        TitleSort[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
