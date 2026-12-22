package dev.serverdev.customtitles.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Writes a text file through a same-directory temp file and an atomic replace with bounded retry. */
public final class AtomicFiles {

    private static final int MOVE_ATTEMPTS = 20;
    private static final long RETRY_MILLIS = 10L;

    private AtomicFiles() {
    }

    public static void write(Path target, String content) throws IOException {
        Path absolute = target.toAbsolutePath();
        Path parent = absolute.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String prefix = absolute.getFileName().toString();
        if (prefix.length() < 3) {
            prefix = "ct-" + prefix;
        }
        Path temp = Files.createTempFile(parent, prefix, ".tmp");
        boolean moved = false;
        try {
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            moveWithRetry(temp, absolute);
            moved = true;
        } finally {
            if (!moved) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException cleanup) {
                    // The original failure is more useful; the leftover temp is harmless.
                }
            }
        }
    }

    private static void moveWithRetry(Path temp, Path target) throws IOException {
        IOException last = null;
        for (int attempt = 0; attempt < MOVE_ATTEMPTS; attempt++) {
            try {
                try {
                    Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                }
                return;
            } catch (IOException error) {
                last = error;
                if (attempt + 1 == MOVE_ATTEMPTS) {
                    break;
                }
                try {
                    Thread.sleep(RETRY_MILLIS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted while replacing " + target, interrupted);
                }
            }
        }
        throw last == null ? new IOException("Could not replace " + target) : last;
    }
}
