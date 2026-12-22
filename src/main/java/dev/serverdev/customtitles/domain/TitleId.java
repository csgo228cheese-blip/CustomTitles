package dev.serverdev.customtitles.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/** Title identifier: letters/digits/underscore/hyphen, up to 32 characters (Cyrillic allowed). */
public final class TitleId {

    private static final Pattern VALID = Pattern.compile("[\\p{L}\\p{N}_-]{1,32}");

    private TitleId() {
    }

    public static String normalize(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isValid(String id) {
        return id != null && VALID.matcher(id).matches();
    }
}
