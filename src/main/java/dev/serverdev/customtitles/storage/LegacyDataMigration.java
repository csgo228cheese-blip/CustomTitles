package dev.serverdev.customtitles.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Copies player/title data from the old plugins/Titles folder without overwriting existing files. */
public final class LegacyDataMigration {

    private static final List<String> DATA_FILES = List.of("players.yml", "titles.yml");

    private LegacyDataMigration() {
    }

    public static boolean migrate(Path legacyDir, Path targetDir, Logger logger) {
        if (legacyDir == null || !Files.isDirectory(legacyDir)) {
            return false;
        }
        boolean copied = false;
        try {
            Files.createDirectories(targetDir);
            for (String name : DATA_FILES) {
                Path source = legacyDir.resolve(name);
                Path target = targetDir.resolve(name);
                if (Files.isRegularFile(source) && !Files.exists(target)) {
                    Files.copy(source, target, StandardCopyOption.COPY_ATTRIBUTES);
                    logger.info("Migrated " + name + " from the legacy Titles data folder");
                    copied = true;
                }
            }
        } catch (IOException error) {
            logger.log(Level.WARNING, "Could not migrate legacy Titles data", error);
        }
        return copied;
    }
}
