package org.dsqrwym.langora.infrastructure.cache.store;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CaffeinePublicContentCacheTest {

    @Test
    void cachesValueUntilTtlExpires() {
        final AtomicLong clockNanos = new AtomicLong(1_000L);
        final var cache = new CaffeinePublicContentCache(Duration.ofSeconds(60), 100, clockNanos::get);
        final AtomicInteger loads = new AtomicInteger();

        assertEquals("v1", cache.getOrLoad("site", "snapshot", String.class, () -> "v" + loads.incrementAndGet()));
        assertEquals("v1", cache.getOrLoad("site", "snapshot", String.class, () -> "v" + loads.incrementAndGet()));
        assertEquals(1, loads.get());

        clockNanos.addAndGet(Duration.ofSeconds(61).toNanos());
        assertEquals("v2", cache.getOrLoad("site", "snapshot", String.class, () -> "v" + loads.incrementAndGet()));
        assertEquals(2, loads.get());
    }

    @Test
    void evictsOnlyTargetNamespace() {
        final var cache = new CaffeinePublicContentCache(Duration.ofSeconds(60), 100);
        final AtomicInteger siteLoads = new AtomicInteger();
        final AtomicInteger navLoads = new AtomicInteger();

        cache.getOrLoad("site", "snapshot", String.class, () -> "site-" + siteLoads.incrementAndGet());
        cache.getOrLoad("nav", "main", String.class, () -> "nav-" + navLoads.incrementAndGet());

        cache.evictNamespace("site");

        assertEquals("site-2", cache.getOrLoad("site", "snapshot", String.class, () -> "site-" + siteLoads.incrementAndGet()));
        assertEquals("nav-1", cache.getOrLoad("nav", "main", String.class, () -> "nav-" + navLoads.incrementAndGet()));
        assertEquals(2, siteLoads.get());
        assertEquals(1, navLoads.get());
    }

    @Test
    void doesNotCacheNullOrLoaderException() {
        final var cache = new CaffeinePublicContentCache(Duration.ofSeconds(60), 100);
        final AtomicInteger loads = new AtomicInteger();

        assertNull(cache.getOrLoad("site", "snapshot", String.class, () -> {
            loads.incrementAndGet();
            return null;
        }));
        assertThrows(IllegalStateException.class, () -> cache.getOrLoad("site", "snapshot", String.class, () -> {
            loads.incrementAndGet();
            throw new IllegalStateException("boom");
        }));
        assertEquals("ready", cache.getOrLoad("site", "snapshot", String.class, () -> {
            loads.incrementAndGet();
            return "ready";
        }));
        assertEquals(3, loads.get());
    }

    @Test
    void coalescesConcurrentLoadsForSameKey() throws Exception {
        final var cache = new CaffeinePublicContentCache(Duration.ofSeconds(60), 100);
        final AtomicInteger loads = new AtomicInteger();
        final int threads = 16;
        final CountDownLatch ready = new CountDownLatch(threads);
        final CountDownLatch start = new CountDownLatch(1);

        try (final ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            final List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return cache.getOrLoad("site", "snapshot", String.class, () -> {
                        loads.incrementAndGet();
                        return "shared-value";
                    });
                }));
            }
            ready.await();
            start.countDown();
            for (final Future<String> future : futures) {
                assertEquals("shared-value", future.get());
            }
        }
        assertEquals(1, loads.get());
    }

    @Test
    void appliesNamespaceTtlAndFallsBackToDefault() {
        final AtomicLong clockNanos = new AtomicLong(1_000L);
        final var cache = new CaffeinePublicContentCache(
                Duration.ofSeconds(60),
                Map.of("site", Duration.ofMinutes(5)),
                100,
                clockNanos::get
        );
        final AtomicInteger siteLoads = new AtomicInteger();
        final AtomicInteger navLoads = new AtomicInteger();

        assertEquals("site-1", cache.getOrLoad("site", "snapshot", String.class, () -> "site-" + siteLoads.incrementAndGet()));
        assertEquals("nav-1", cache.getOrLoad("nav", "main", String.class, () -> "nav-" + navLoads.incrementAndGet()));

        clockNanos.addAndGet(Duration.ofSeconds(61).toNanos());
        assertEquals("nav-2", cache.getOrLoad("nav", "main", String.class, () -> "nav-" + navLoads.incrementAndGet()));
        assertEquals("site-1", cache.getOrLoad("site", "snapshot", String.class, () -> "site-" + siteLoads.incrementAndGet()));
        assertEquals(2, navLoads.get());
        assertEquals(1, siteLoads.get());

        clockNanos.addAndGet(Duration.ofSeconds(240).toNanos());
        assertEquals("site-2", cache.getOrLoad("site", "snapshot", String.class, () -> "site-" + siteLoads.incrementAndGet()));
        assertEquals(2, siteLoads.get());
    }

    @Test
    void explicitTtlOverridesConfiguredTtl() {
        final AtomicLong clockNanos = new AtomicLong(1_000L);
        final var cache = new CaffeinePublicContentCache(
                Duration.ofSeconds(60),
                Map.of("site", Duration.ofMinutes(5)),
                100,
                clockNanos::get
        );
        final AtomicInteger loads = new AtomicInteger();

        assertEquals("short-1", cache.getOrLoad("site", "short", Duration.ofSeconds(10), String.class,
                () -> "short-" + loads.incrementAndGet()));

        clockNanos.addAndGet(Duration.ofSeconds(11).toNanos());
        assertEquals("short-2", cache.getOrLoad("site", "short", Duration.ofSeconds(10), String.class,
                () -> "short-" + loads.incrementAndGet()));
        assertEquals(2, loads.get());
    }
}
