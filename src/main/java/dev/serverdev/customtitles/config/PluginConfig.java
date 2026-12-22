package dev.serverdev.customtitles.config;

import java.util.List;
import dev.serverdev.customtitles.domain.TitleSort;

/** Typed plugin configuration. Read once on load/reload. */
public record PluginConfig(
        boolean enabled,
        String defaultHead,
        List<String> defaultLore,
        String activeLore,
        TitleSort sortDefault,
        boolean glintActive,
        boolean placeholderLeadingSpace,
        boolean placeholderResolveNested,
        boolean debug) {
}
