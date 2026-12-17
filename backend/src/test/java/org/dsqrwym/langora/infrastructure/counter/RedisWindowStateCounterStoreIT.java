package org.dsqrwym.langora.infrastructure.counter;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class RedisWindowStateCounterStoreIT {

    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    private static LettuceConnectionFactory factory;
    private static StringRedisTemplate template;

    @BeforeAll
    static void setUp() {
        factory = new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(6379));
        factory.afterPropertiesSet();
        template = new StringRedisTemplate(factory);
        template.afterPropertiesSet();
    }

    @AfterAll
    static void tearDown() {
        if (factory != null) {
            factory.destroy();
        }
    }

    @Test
    void incrementsInspectsResetsAndIsolatesByPrefix() {
        final var loginStore = new RedisWindowCounterStore(template, "langora:login_attempt:");
        final var rateLimitStore = new RedisWindowCounterStore(template, "langora:rl:");
        final Duration window = Duration.ofMinutes(15);

        final WindowCounterStore.WindowCount first = loginStore.increment("account:1", window);
        assertEquals(1L, first.count());

        final WindowCounterStore.WindowCount second = loginStore.increment("account:1", window);
        assertEquals(2L, second.count());
        assertTrue(second.retryAfter().toSeconds() > 0);
        assertEquals(2L, loginStore.inspect("account:1").count());

        // 同名 key 在不同前缀下互相隔离
        assertEquals(0L, rateLimitStore.inspect("account:1").count());

        loginStore.reset("account:1");
        assertEquals(0L, loginStore.inspect("account:1").count());
    }

    @Test
    void tryAcquireAllowsUpToLimitAndSkipsWritesAfterExhaustion() {
        final var rateLimitStore = new RedisWindowCounterStore(template, "langora:rl:");
        final Duration window = Duration.ofSeconds(30);

        assertEquals(1L, rateLimitStore.tryAcquire("public-read:ip:198.51.100.9", 2, window).count());
        assertEquals(2L, rateLimitStore.tryAcquire("public-read:ip:198.51.100.9", 2, window).count());

        final WindowCounterStore.WindowCount rejected =
                rateLimitStore.tryAcquire("public-read:ip:198.51.100.9", 2, window);
        assertEquals(3L, rejected.count());
        assertTrue(rejected.retryAfter().toMillis() > 0);
        assertEquals(2L, rateLimitStore.inspect("public-read:ip:198.51.100.9").count());

        rateLimitStore.reset("public-read:ip:198.51.100.9");
        assertEquals(0L, rateLimitStore.inspect("public-read:ip:198.51.100.9").count());
    }
}