package dev.serverdev.customtitles.domain;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Parsed head icon source for a menu title.
 *
 * <p>Supported values: {@code self}, {@code player:<name>} / {@code <name>},
 * {@code material:<MATERIAL>} and {@code texture:<base64>[|<signature>]} (a texture URL is also
 * accepted after {@code texture:} and is encoded as a skin property).</p>
 */
public record HeadSpec(Kind kind, String value, String signature) {

    public enum Kind { SELF, PLAYER, MATERIAL, TEXTURE }

    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    public static Optional<HeadSpec> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String text = raw.trim();
        if (text.isEmpty()) {
            return Optional.empty();
        }
        if (text.equalsIgnoreCase("self")) {
            return Optional.of(new HeadSpec(Kind.SELF, "", null));
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.startsWith("material:")) {
            String material = text.substring("material:".length()).trim();
            return material.isEmpty() ? Optional.empty() : Optional.of(new HeadSpec(Kind.MATERIAL, material, null));
        }
        if (lower.startsWith("texture:")) {
            String rest = text.substring("texture:".length()).trim();
            if (rest.isEmpty()) {
                return Optional.empty();
            }
            int bar = rest.indexOf('|');
            String texture = (bar >= 0 ? rest.substring(0, bar) : rest).trim();
            String signature = bar >= 0 ? rest.substring(bar + 1).trim() : null;
            if (texture.isEmpty() || !isValidTexture(texture)) {
                return Optional.empty();
            }
            return Optional.of(new HeadSpec(Kind.TEXTURE, texture, signature == null || signature.isEmpty() ? null : signature));
        }
        if (lower.startsWith("player:")) {
            String name = text.substring("player:".length()).trim();
            return PLAYER_NAME.matcher(name).matches()
                    ? Optional.of(new HeadSpec(Kind.PLAYER, name, null))
                    : Optional.empty();
        }
        return PLAYER_NAME.matcher(text).matches()
                ? Optional.of(new HeadSpec(Kind.PLAYER, text, null))
                : Optional.empty();
    }

    public static boolean isValidTexture(String texture) {
        if (isHttpUrl(texture)) {
            return true;
        }
        try {
            String json = new String(Base64.getDecoder().decode(padBase64(texture)), StandardCharsets.UTF_8);
            return json.contains("\"textures\"") && json.contains("\"url\"");
        } catch (IllegalArgumentException error) {
            return false;
        }
    }

    /** Returns the base64 texture property value; an http(s) URL is wrapped into the skin JSON. */
    public static String textureValue(String texture) {
        if (!isHttpUrl(texture)) {
            return padBase64(texture);
        }
        String escaped = texture.replace("\\", "\\\\").replace("\"", "\\\"");
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + escaped + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean isHttpUrl(String value) {
        if (!value.regionMatches(true, 0, "http://", 0, 7)
                && !value.regionMatches(true, 0, "https://", 0, 8)) {
            return false;
        }
        try {
            URI uri = URI.create(value);
            return uri.getHost() != null && !uri.getHost().isBlank();
        } catch (IllegalArgumentException error) {
            return false;
        }
    }

    private static String padBase64(String value) {
        String trimmed = value.trim();
        int remainder = trimmed.length() % 4;
        if (remainder == 0) {
            return trimmed;
        }
        return trimmed + "=".repeat(4 - remainder);
    }
}
