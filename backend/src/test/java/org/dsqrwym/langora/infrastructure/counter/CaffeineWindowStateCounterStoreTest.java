package org.dsqrwym.langora.infrastructure.counter;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CaffeineWindowStateCounterStoreTest {
    @Test
    void incrementsWithinOneFixedWindowAndStartsANewWindowAfterExpiry() {
        final AtomicLong clock = new AtomicLong(1_000L);
        final var store = new CaffeineWindowCounterStore(10, clock::get);

        final WindowCounterStore.WindowCount first = store.increment("account:7", Duration.ofSeconds(10));
        assertEquals(1L, first.count());
        assertEquals(10L, first.retryAfter().toSeconds());

        // 过了 4 秒再递增 仍在同一窗口，剩余时间应为 6 秒 证明窗口没有顺延
        clock.addAndGet(Duration.ofSeconds(4).toNanos());
        final WindowCounterStore.WindowCount second = store.increment("account:7", Duration.ofSeconds(10));
        assertEquals(2L, second.count());
        assertEquals(6L, second.retryAfter().toSeconds());

        // 再过 6 秒到达第 10 秒 窗口到期，inspect 返回 0，下一次 increment 重新从 1 开始
        clock.addAndGet(Duration.ofSeconds(6).toNanos());
        assertEquals(0L, store.inspect("account:7").count());
        assertEquals(1L, store.increment("account:7", Duration.ofSeconds(10)).count());
    }

    @Test
    void resetRemovesTheCounter() {
        final var store = new CaffeineWindowCounterStore(10, System::nanoTime);
        store.increment("account:7", Duration.ofMinutes(15));

        store.reset("account:7");

        assertEquals(0L, store.inspect("account:7").count());
    }

    @Test
    void incrementsAtomicallyUnderConcurrency() throws Exception {
        final var store = new CaffeineWindowCounterStore(100, System::nanoTime);
        final int threads = 16;
        final int perThread = 50;
        final CountDownLatch ready = new CountDownLatch(threads);
        final CountDownLatch start = new CountDownLatch(1);

        try (final ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            final List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    for (int j = 0; j < perThread; j++) {
                        store.increment("public-read:ip:203.0.113.7", Duration.ofMinutes(1));
                    }
                    return null;
                }));
            }
            ready.await();
            start.countDown();
            for (final Future<?> future : futures) {
                future.get();
            }
        }

        assertEquals((long) threads * perThread, store.inspect("public-read:ip:203.0.113.7").count());
    }

    @Test
    void tryAcquireAllowsUpToLimitShortCircuitsAndResetsAfterExpiry() {
        final AtomicLong clock = new AtomicLong(1_000L);
        final var store = new CaffeineWindowCounterStore(10, clock::get);

        final WindowCounterStore.WindowCount first = store.tryAcquire("public-read:ip:1.2.3.4", 2, Duration.ofSeconds(10));
        assertEquals(1L, first.count());
        assertEquals(10L, first.retryAfter().toSeconds());

        final WindowCounterStore.WindowCount second = store.tryAcquire("public-read:ip:1.2.3.4", 2, Duration.ofSeconds(10));
        assertEquals(2L, second.count());

        clock.addAndGet(Duration.ofSeconds(4).toNanos());
        final WindowCounterStore.WindowCount third = store.tryAcquire("public-read:ip:1.2.3.4", 2, Duration.ofSeconds(10));
        final WindowCounterStore.WindowCount fourth = store.tryAcquire("public-read:ip:1.2.3.4", 2, Duration.ofSeconds(10));
        assertEquals(3L, third.count());
        assertEquals(3L, fourth.count());
        assertEquals(6L, fourth.retryAfter().toSeconds());
        assertEquals(2L, store.inspect("public-read:ip:1.2.3.4").count());

        clock.addAndGet(Duration.ofSeconds(6).toNanos());
        assertEquals(1L, store.tryAcquire("public-read:ip:1.2.3.4", 2, Duration.ofSeconds(10)).count());
    }

    @Test
    void tryAcquireAdmitsExactLimitUnderHighConcurrency() throws Exception {
        final var store = new CaffeineWindowCounterStore(100, System::nanoTime);
        final int threads = 32;
        final int perThread = 200;
        final int limit = 50;
        final CountDownLatch ready = new CountDownLatch(threads);
        final CountDownLatch start = new CountDownLatch(1);
        final AtomicLong allowed = new AtomicLong();
        final AtomicLong rejected = new AtomicLong();

        try (final ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            final List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    for (int j = 0; j < perThread; j++) {
                        final WindowCounterStore.WindowCount res =
                                store.tryAcquire("public-read:ip:203.0.113.8", limit, Duration.ofMinutes(1));
                        if (res.count() <= limit) {
                            allowed.incrementAndGet();
                        } else {
                            rejected.incrementAndGet();
                        }
                    }
                    return null;
                }));
            }
            ready.await();
            start.countDown();
            for (final Future<?> future : futures) {
                future.get();
            }
        }

        assertEquals(limit, allowed.get());
        assertEquals((long) threads * perThread - limit, rejected.get());
        assertTrue(store.inspect("public-read:ip:203.0.113.8").count() <= limit + threads);
    }
}
