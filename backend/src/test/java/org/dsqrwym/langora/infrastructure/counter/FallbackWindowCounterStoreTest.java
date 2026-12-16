package org.dsqrwym.langora.infrastructure.counter;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;

class FallbackWindowCounterStoreTest {

    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final Duration COOLDOWN = Duration.ofSeconds(30);

    @Test
    void usesPrimaryWhenHealthy() {
        final WindowCounterStore primary = mock(WindowCounterStore.class);
        final WindowCounterStore fallback = mock(WindowCounterStore.class);
        final var store = new FallbackWindowCounterStore(primary, fallback, COOLDOWN, "test", () -> 1_000L);
        final var state = new WindowCounterStore.WindowCount(2L, Duration.ofSeconds(5));
        given(primary.inspect("account:7")).willReturn(state);

        assertSame(state, store.inspect("account:7"));
        then(fallback).shouldHaveNoInteractions();
    }

    @Test
    void fallsBackAndStaysDegradedDuringCooldownThenRecovers() {
        final AtomicLong clock = new AtomicLong(1_000L);
        final WindowCounterStore primary = mock(WindowCounterStore.class);
        final WindowCounterStore fallback = mock(WindowCounterStore.class);
        final var store = new FallbackWindowCounterStore(primary, fallback, COOLDOWN, "test", clock::get);
        final var fallbackState = new WindowCounterStore.WindowCount(3L, Duration.ofSeconds(10));
        final var primaryState = new WindowCounterStore.WindowCount(1L, Duration.ofSeconds(5));

        given(primary.inspect("account:7"))
                .willThrow(new IllegalStateException("redis down"))
                .willReturn(primaryState);
        given(fallback.inspect("account:7")).willReturn(fallbackState);

        assertSame(fallbackState, store.inspect("account:7"));
        clock.addAndGet(COOLDOWN.toNanos() - 1);
        assertSame(fallbackState, store.inspect("account:7"));

        clock.addAndGet(2);
        assertSame(primaryState, store.inspect("account:7"));

        then(primary).should(times(2)).inspect("account:7");
        then(fallback).should(times(2)).inspect("account:7");
    }

    @Test
    void incrementFallsBackAndResetClearsBothStores() {
        final WindowCounterStore primary = mock(WindowCounterStore.class);
        final WindowCounterStore fallback = mock(WindowCounterStore.class);
        final var store = new FallbackWindowCounterStore(primary, fallback, COOLDOWN, "test", () -> 1_000L);
        final var fallbackState = new WindowCounterStore.WindowCount(4L, WINDOW);
        given(primary.increment("k", WINDOW)).willThrow(new IllegalStateException("redis down"));
        given(fallback.increment("k", WINDOW)).willReturn(fallbackState);

        assertSame(fallbackState, store.increment("k", WINDOW));
        store.reset("k");

        then(primary).should().reset("k");
        then(fallback).should().reset("k");
    }
}