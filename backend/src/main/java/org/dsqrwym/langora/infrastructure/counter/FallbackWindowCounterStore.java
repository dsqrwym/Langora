package org.dsqrwym.langora.infrastructure.counter;

import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

@Slf4j
public final class FallbackWindowCounterStore implements WindowCounterStore {
    private static final long WARN_INTERVAL_NANOS = Duration.ofMinutes(1).toNanos();

    private final WindowCounterStore primary;
    private final WindowCounterStore fallback;
    private final long cooldownNanos;
    private final String storeName;
    private final LongSupplier nanoClock;

    private final AtomicLong degradedUntilNanos = new AtomicLong();
    private final AtomicLong lastWarnNanos = new AtomicLong(Long.MIN_VALUE);

    public FallbackWindowCounterStore(
            final WindowCounterStore primary,
            final WindowCounterStore fallback,
            final Duration cooldown,
            final String storeName
    ) {
        this(primary, fallback, cooldown, storeName, System::nanoTime);
    }

    FallbackWindowCounterStore(
            final WindowCounterStore primary,
            final WindowCounterStore fallback,
            final Duration cooldown,
            final String storeName,
            final LongSupplier nanoClock
    ) {
        this.primary = primary;
        this.fallback = fallback;
        this.cooldownNanos = cooldown.toNanos();
        this.storeName = storeName;
        this.nanoClock = nanoClock;
    }

    @Override
    public WindowCount inspect(String key) {
        if (isDegraded()) {
            return fallback.inspect(key);
        }

        try {
            return primary.inspect(key);
        } catch (RuntimeException ex) {
            degrade("inspect", ex);
            return fallback.inspect(key);
        }
    }

    @Override
    public WindowCount increment(String key, Duration window) {
        if (isDegraded()) {
            return fallback.increment(key, window);
        }

        try {
            return primary.increment(key, window);
        } catch (final RuntimeException ex) {
            degrade("increment", ex);
            return fallback.increment(key, window);
        }
    }

    @Override
    public WindowCount tryAcquire(String key, int limit, Duration window) {
        if (isDegraded()) {
            return fallback.tryAcquire(key, limit, window);
        }

        try {
            return primary.tryAcquire(key, limit, window);
        } catch (final RuntimeException ex) {
            degrade("tryAcquire", ex);
            return fallback.tryAcquire(key, limit, window);
        }
    }

    @Override
    public void reset(String key) {
        try {
            primary.reset(key);
        } catch (final RuntimeException ex) {
            degrade("reset", ex);
        }

        fallback.reset(key);
    }

    private boolean isDegraded() {
        final long until = degradedUntilNanos.get();
        return until != 0L && nanoClock.getAsLong() - until < 0L;
    }

    private void degrade(final String operation, final RuntimeException ex) {
        final long now = nanoClock.getAsLong();
        degradedUntilNanos.set(now + cooldownNanos);

        final long last = lastWarnNanos.get();
        final boolean due = last == Long.MIN_VALUE || now - last >= WARN_INTERVAL_NANOS;
        if (due && lastWarnNanos.compareAndSet(last, now)) {
            log.warn("[WindowCounterStore:{}] Redis {} failed; falling back to Caffeine for {}: {}",
                    storeName, operation, Duration.ofNanos(cooldownNanos), ex.toString());
        }
    }
}
