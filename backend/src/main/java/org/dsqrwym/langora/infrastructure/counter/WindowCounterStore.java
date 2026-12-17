package org.dsqrwym.langora.infrastructure.counter;

import java.time.Duration;

/**
 * Storage contract for fixed-window counters
 */
public interface WindowCounterStore {
    record WindowCount(long count, Duration retryAfter) {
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
    WindowCount inspect(String key);

    /**
     * Atomic increment the counter for the given key within the specified window
     *
     * @param key    The key to increment
     * @param window The time window to consider for the increment
     * @return The updated window counter
     */
    WindowCount increment(String key, Duration window);

    /**
     * Atomically acquire one permit within limit for the current window
     * Once exhausted, no further writes are allowed until the window resets
     * @param key The key to acquire
     * @param limit The limit of permits within the window
     * @param window The time window to consider for the acquisition
     * @return The updated window counter
     */
    WindowCount tryAcquire(String key, int limit, Duration window);

    /**
     * Reset the counter for the given key
     *
     * @param key The key to reset
     */
    void reset(String key);
}
