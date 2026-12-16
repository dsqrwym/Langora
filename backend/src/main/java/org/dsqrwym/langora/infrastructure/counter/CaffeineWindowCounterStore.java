package org.dsqrwym.langora.infrastructure.counter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import org.jspecify.annotations.NonNull;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;

public final class CaffeineWindowCounterStore implements WindowCounterStore {
    private record Window(long count, long expiresAtNanos) {
        boolean isExpired(final long nowNanos) {
            return nowNanos - expiresAtNanos >= 0L;
        }
    }

    private final Cache<String, Window> windows;
    private final LongSupplier nanoClock;

    public CaffeineWindowCounterStore(final long maxEntries) {
        this(maxEntries, System::nanoTime);
    }

    CaffeineWindowCounterStore(final long maxEntries, final @NonNull LongSupplier nanoClock) {
        this.nanoClock = nanoClock;
        this.windows = Caffeine.newBuilder()
                .maximumSize(maxEntries)
                .expireAfter(new Expiry<String, Window>() {
                    @Override
                    public long expireAfterCreate(@NonNull String key, @NonNull Window value, long currentTime) {
                        return Math.max(1L, value.expiresAtNanos() - currentTime);
                    }

                    @Override
                    public long expireAfterUpdate(@NonNull String key, @NonNull Window value, long currentTime, long currentDuration) {
                        return Math.max(1L, value.expiresAtNanos() - currentTime);
                    }

                    @Override
                    public long expireAfterRead(@NonNull String key, @NonNull Window value, long currentTime, long currentDuration) {
                        return currentDuration;
                    }
                })
                .ticker(nanoClock::getAsLong)
                .build();
    }

    @Override
    public @NonNull WindowCount inspect(@NonNull String key) {
        final Window current = windows.getIfPresent(key);
        if (current == null) {
            return WindowCount.EMPTY;
        }

        final long now = nanoClock.getAsLong();
        if (current.isExpired(now)) {
            windows.asMap().remove(key, current);
            return WindowCount.EMPTY;
        }

        final long remainingNanos = Math.max(0L, current.expiresAtNanos() - now);

        return new WindowCount(current.count(), Duration.ofNanos(remainingNanos));
    }

    @Override
    public @NonNull WindowCount increment(@NonNull String key, @NonNull Duration window) {
        final AtomicReference<WindowCount> result = new AtomicReference<>();
        windows.asMap().compute(key, (ignored, current) -> {
            final long now = nanoClock.getAsLong();
            final Window updated = (current == null || current.isExpired(now))
                    // new window or expired window
                    ? new Window(1L, now + window.toNanos())
                    // update existing window
                    : new Window(current.count() + 1L, current.expiresAtNanos());

            final long remainingNanos = Math.max(0L, updated.expiresAtNanos() - now);
            // set in same lock
            result.set(new WindowCount(updated.count(), Duration.ofNanos(remainingNanos)));

            return updated;
        });


        return result.get();
    }

    @Override
    public void reset(@NonNull String key) {
        windows.invalidate(key);
    }
}
