package org.dsqrwym.langora.infrastructure.counter;

import org.jspecify.annotations.NonNull;

import java.time.Duration;

/**
 * Storage contract for fixed-window counters
 */
public interface WindowCounterStore {
    record WindowCount(long count, @NonNull Duration retryAfter) {
        public static final WindowCount EMPTY = new WindowCount(0, Duration.ZERO);

        public boolean reached(final int threshold) {
            return count >= threshold;
        }
    }

    /**
     * Only read
     *
     * @param key The key to inspect
     * @return The window counter
     */
    @NonNull WindowCount inspect(@NonNull String key);

    /**
     * Atomic increment the counter for the given key within the specified window
     *
     * @param key    The key to increment
     * @param window The time window to consider for the increment
     * @return The updated window counter
     */
    @NonNull WindowCount increment(@NonNull String key, @NonNull Duration window);

    /**
     * Reset the counter for the given key
     *
     * @param key The key to reset
     */
    void reset(@NonNull String key);
}
