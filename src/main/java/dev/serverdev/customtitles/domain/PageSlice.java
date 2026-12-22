package dev.serverdev.customtitles.domain;

import java.util.List;

/** Page slicing for the menu. Page numbers start at 1. */
public final class PageSlice {

    private PageSlice() {
    }

    public static int pageCount(int total, int pageSize) {
        if (pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be > 0");
        }
        if (total <= 0) {
            return 1;
        }
        return (total + pageSize - 1) / pageSize;
    }

    public static int clampPage(int page, int total, int pageSize) {
        int max = pageCount(total, pageSize);
        return Math.max(1, Math.min(page, max));
    }

    public static <T> List<T> slice(List<T> items, int page, int pageSize) {
        int clamped = clampPage(page, items.size(), pageSize);
        int from = (clamped - 1) * pageSize;
        if (from >= items.size()) {
            return List.of();
        }
        int to = Math.min(from + pageSize, items.size());
        return List.copyOf(items.subList(from, to));
    }

    public static boolean hasNext(int page, int total, int pageSize) {
        return page < pageCount(total, pageSize);
    }

    public static boolean hasPrev(int page) {
        return page > 1;
    }
}
