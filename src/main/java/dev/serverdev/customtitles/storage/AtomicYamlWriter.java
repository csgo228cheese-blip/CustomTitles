package dev.serverdev.customtitles.storage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Single-thread YAML writer per file. Snapshots are serialized on the caller thread and coalesced:
 * only the latest pending text is written, and every write replaces the file atomically.
 */
public final class AtomicYamlWriter implements AutoCloseable {

    private static final long FLUSH_TIMEOUT_SECONDS = 10L;

    private final Path target;
    private final Logger logger;
    private final ExecutorService executor;
    private final Object lock = new Object();
    private String pending;
    private boolean scheduled;
    private boolean closed;

    public AtomicYamlWriter(Path target, Logger logger) {
        this.target = target;
        this.logger = logger;
        String threadName = "CustomTitles-save-" + target.getFileName();
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, threadName);
            thread.setDaemon(true);
            return thread;
        });
    }

    public void write(String yaml) {
        if (yaml == null) {
            return;
        }
        synchronized (lock) {
            if (closed) {
                logger.warning("Ignoring write after shutdown for " + target.getFileName());
                return;
            }
            pending = yaml;
            if (!scheduled) {
                scheduled = true;
                try {
                    executor.execute(this::drain);
                } catch (RejectedExecutionException rejected) {
                    scheduled = false;
                    logger.log(Level.SEVERE, "Could not schedule save for " + target.getFileName(), rejected);
                }
            }
        }
    }

    private void drain() {
        while (true) {
            String content;
            synchronized (lock) {
                content = pending;
                pending = null;
                if (content == null) {
                    scheduled = false;
                    return;
                }
            }
            try {
                AtomicFiles.write(target, content);
            } catch (IOException error) {
                logger.log(Level.SEVERE, "Could not save " + target.getFileName(), error);
            }
        }
    }

    /** Waits until every snapshot submitted before this call has been written (or failed with a log). */
    public void flush() {
        synchronized (lock) {
            if (closed) {
                return;
            }
        }
        try {
            Future<?> barrier = executor.submit(() -> { });
            barrier.get(FLUSH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            logger.warning("Interrupted while flushing " + target.getFileName());
        } catch (ExecutionException | TimeoutException error) {
            logger.log(Level.WARNING, "Could not flush " + target.getFileName(), error);
        } catch (RejectedExecutionException rejected) {
            // Already closed; nothing left to wait for.
        }
    }

    @Override
    public void close() {
        flush();
        synchronized (lock) {
            if (closed) {
                return;
            }
            closed = true;
        }
        executor.shutdown();
        try {
            if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }
}
