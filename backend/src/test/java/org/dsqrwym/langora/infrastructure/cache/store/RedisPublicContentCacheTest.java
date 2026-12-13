package org.dsqrwym.langora.infrastructure.cache.store;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RedisPublicContentCacheTest {

    private static final Duration TTL = Duration.ofSeconds(60);
    private static final Duration COOLDOWN = Duration.ofSeconds(30);

    @Mock
    private StringRedisTemplate redis;

    @Mock
    private ValueOperations<String, String> valueOps;

    private AtomicLong clockNanos;
    private RedisPublicContentCache cache;

    @BeforeEach
    void setUp() {
        clockNanos = new AtomicLong(1_000L);
        cache = new RedisPublicContentCache(redis, new JsonMapper(), TTL, COOLDOWN, clockNanos::get);
    }

    @Test
    void returnsCachedValueWithoutInvokingLoader() {
        given(redis.execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any()))
                .willReturn("0:\"hello\"");
        final AtomicInteger loads = new AtomicInteger();

        final String result = cache.getOrLoad("site", "snapshot", String.class, () -> {
            loads.incrementAndGet();
            return "fresh";
        });

        assertEquals("hello", result);
        assertEquals(0, loads.get());
        verify(redis, never()).opsForValue();
    }

    @Test
    void loadsAndStoresUnderReturnedVersionOnMiss() {
        given(redis.opsForValue()).willReturn(valueOps);
        given(redis.execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any()))
                .willReturn("2:");

        final String result = cache.getOrLoad("site", "snapshot", String.class, () -> "fresh");

        assertEquals("fresh", result);
        verify(valueOps).set("langora:cache:public:site:v2:snapshot", "\"fresh\"", TTL);
    }

    @Test
    void reloadsWithoutDegradingWhenDeserializationFails() {
        given(redis.opsForValue()).willReturn(valueOps);
        given(redis.execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any()))
                .willReturn("0:{bad-json", "0:\"fresh\"");

        assertEquals("fresh", cache.getOrLoad("site", "snapshot", String.class, () -> "fresh"));
        verify(valueOps).set("langora:cache:public:site:v0:snapshot", "\"fresh\"", TTL);

        assertEquals("fresh", cache.getOrLoad("site", "snapshot", String.class, () -> "unused"));
        verify(redis, times(2)).execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any());
    }

    @Test
    void bypassesRedisDuringCooldownAndRecoversAfterCooldown() {
        given(redis.execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any()))
                .willThrow(new RuntimeException("redis down"))
                .willReturn("0:\"recovered\"");

        assertEquals("db-1", cache.getOrLoad("site", "snapshot", String.class, () -> "db-1"));
        assertEquals("db-2", cache.getOrLoad("site", "snapshot", String.class, () -> "db-2"));
        verify(redis, times(1)).execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any());

        clockNanos.addAndGet(COOLDOWN.toNanos() + 1L);
        assertEquals("recovered", cache.getOrLoad("site", "snapshot", String.class, () -> "db-3"));
        verify(redis, times(2)).execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any());
    }

    @Test
    void propagatesLoaderExceptionWithoutDegrading() {
        given(redis.execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any()))
                .willReturn("0:", "0:\"ok\"");

        assertThrows(IllegalStateException.class, () ->
                cache.getOrLoad("site", "snapshot", String.class, () -> {
                    throw new IllegalStateException("db down");
                }));

        assertEquals("ok", cache.getOrLoad("site", "snapshot", String.class, () -> "unused"));
        verify(redis, times(2)).execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any());
    }

    @Test
    void evictNamespaceSwallowsRedisFailureAndEntersCooldown() {
        given(redis.opsForValue()).willReturn(valueOps);
        given(valueOps.increment("langora:cache:public:site:ver"))
                .willThrow(new RuntimeException("redis down"));

        cache.evictNamespace("site");

        assertEquals("db-fallback", cache.getOrLoad("site", "snapshot", String.class, () -> "db-fallback"));
        verify(redis, never()).execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any());
    }

    @Test
    void usesNamespaceTtlWhenConfigured() {
        final var cacheWithNamespaceTtls = new RedisPublicContentCache(
                redis,
                new JsonMapper(),
                TTL,
                Map.of("site", Duration.ofMinutes(5)),
                COOLDOWN,
                clockNanos::get
        );
        given(redis.opsForValue()).willReturn(valueOps);
        given(redis.execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any()))
                .willReturn("0:", "0:");

        cacheWithNamespaceTtls.getOrLoad("site", "snapshot", String.class, () -> "site-val");
        cacheWithNamespaceTtls.getOrLoad("nav", "main", String.class, () -> "nav-val");

        verify(valueOps).set("langora:cache:public:site:v0:snapshot", "\"site-val\"", Duration.ofMinutes(5));
        verify(valueOps).set("langora:cache:public:nav:v0:main", "\"nav-val\"", TTL);
    }

    @Test
    void explicitTtlOverridesConfiguredTtl() {
        final var cacheWithNamespaceTtls = new RedisPublicContentCache(
                redis,
                new JsonMapper(),
                TTL,
                Map.of("site", Duration.ofMinutes(5)),
                COOLDOWN,
                clockNanos::get
        );
        given(redis.opsForValue()).willReturn(valueOps);
        given(redis.execute(ArgumentMatchers.<RedisScript<String>>any(), anyList(), any(), any()))
                .willReturn("0:");

        final String result = cacheWithNamespaceTtls.getOrLoad(
                "site", "short", Duration.ofSeconds(15), String.class, () -> "fresh");

        assertEquals("fresh", result);
        verify(valueOps).set("langora:cache:public:site:v0:short", "\"fresh\"", Duration.ofSeconds(15));
    }
}
