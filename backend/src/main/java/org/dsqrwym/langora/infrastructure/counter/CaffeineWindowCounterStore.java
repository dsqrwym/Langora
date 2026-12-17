package org.dsqrwym.langora.infrastructure.counter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;

public final class CaffeineWindowCounterStore implements WindowCounterStore {
    private record WindowState(AtomicLong count, long expiresAtNanos) {
        WindowState(final long initialCount, final long expiresAtNanos) {
            this(new AtomicLong(initialCount), expiresAtNanos);
        }

        boolean isExpired(final long nowNanos) {
            return nowNanos - expiresAtNanos >= 0L;
        }
    }

    private final Cache<String, WindowState> windows;
    private final LongSupplier nanoClock;

    public CaffeineWindowCounterStore(final long maxEntries) {
        this(maxEntries, System::nanoTime);
    }

    CaffeineWindowCounterStore(final long maxEntries, final LongSupplier nanoClock) {
        this.nanoClock = nanoClock;
        this.windows = Caffeine.newBuilder()
                .maximumSize(maxEntries)
                .expireAfter(new Expiry<String, WindowState>() {
                    @Override
                    public long expireAfterCreate(String key, WindowState value, long currentTime) {
                        return Math.max(1L, value.expiresAtNanos() - currentTime);
                    }

                    @Override
                    public long expireAfterUpdate(String key, WindowState value, long currentTime, long currentDuration) {
                        return Math.max(1L, value.expiresAtNanos() - currentTime);
                    }

                    @Override
                    public long expireAfterRead(String key, WindowState value, long currentTime, long currentDuration) {
                        return currentDuration;
                    }
                })
                .ticker(nanoClock::getAsLong)
                .build();
    }

    @Override
    public WindowCount inspect(String key) {
        final WindowState current = windows.getIfPresent(key);
        if (current == null) {
            return WindowCount.EMPTY;
        }

        final long now = nanoClock.getAsLong();
        if (current.isExpired(now)) {
            windows.asMap().remove(key, current);
            return WindowCount.EMPTY;
        }

        final long remainingNanos = Math.max(0L, current.expiresAtNanos() - now);

        return new WindowCount(current.count().get(), Duration.ofNanos(remainingNanos));
    }

    @Override
    public WindowCount increment(String key, Duration window) {
        // Lock free fast path for an active window
        final WindowState current = windows.getIfPresent(key);
        if (current != null) {
            final long now = nanoClock.getAsLong();
            if (!current.isExpired(now)) {
                final long updated = current.count.incrementAndGet();
                return new WindowCount(updated, Duration.ofNanos(Math.max(0L, current.expiresAtNanos - now)));
            }
        }

        final AtomicReference<@Nullable WindowCount> result = new AtomicReference<>();
        windows.asMap().compute(key, (ignored, existing) -> {
            final long lockedNow = nanoClock.getAsLong();
            // new window or expired window
            if (existing == null || existing.isExpired(lockedNow)) {
                final long windowNanos = window.toNanos();
                final WindowState fresh = new WindowState(1L, lockedNow + windowNanos);
                result.set(new WindowCount(1L, Duration.ofNanos(Math.max(0L, windowNanos))));
                return fresh;
            }
            // update existing window
            final long updated = existing.count.incrementAndGet();
            result.set(new WindowCount(updated, Duration.ofNanos(Math.max(0L, existing.expiresAtNanos - lockedNow))));
            return existing;
        });


        return Objects.requireNonNull(result.get());
    }

    @Override
    public WindowCount tryAcquire(String key, int limit, Duration window) {
        // Lock free fast path
        final WindowState current = windows.getIfPresent(key);
        if (current != null) {
            final long now = nanoClock.getAsLong();
            if (!current.isExpired(now)) {
                return tryIncrementExisting(current, limit, now);
            }
        }

        final AtomicReference<@Nullable WindowCount> result = new AtomicReference<>();
        windows.asMap().compute(key, (ignored, existing) -> {
            final long lockedNow = nanoClock.getAsLong();
            if (existing == null || existing.isExpired(lockedNow)) {
                final long windowNanos = window.toNanos();
                final WindowState fresh = new WindowState(1L, lockedNow + windowNanos);
                result.set(new WindowCount(1L, Duration.ofNanos(Math.max(0L, windowNanos))));
                return fresh;
            }
            result.set(tryIncrementExisting(existing, limit, lockedNow));
            return existing;
        });

        return Objects.requireNonNull(result.get());
    }

    private static WindowCount tryIncrementExisting(
            final WindowState state,
            final int limit,
            final long now
    ) {
        final long remainingNanos = Math.max(0L, state.expiresAtNanos - now);
        // volatile read
        if (state.count.get() >= limit) {
            return new WindowCount(limit + 1L, Duration.ofNanos(remainingNanos));
        }
        // atomic increment
        final long updated = state.count.incrementAndGet();
        return new WindowCount(updated, Duration.ofNanos(remainingNanos));
    }

    @Override
    public void reset(String key) {
        windows.invalidate(key);
    }
}
