package org.dsqrwym.langora.infrastructure.ratelimit;

import org.dsqrwym.langora.infrastructure.counter.CaffeineWindowCounterStore;
import org.dsqrwym.langora.infrastructure.web.exception.RateLimitedException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitServiceTest {

    @Test
    void enforcesConfiguredRuleAndThrowsRateLimitedWithRetryAfter() {
        final var props = new RateLimitProperties(
                true,
                RateLimitProperties.Store.MEMORY,
                new RateLimitRule(10, Duration.ofMinutes(1)),
                Map.of(RateLimitRules.PUBLIC_READ, new RateLimitRule(2, Duration.ofSeconds(30))),
                1_000L,
                Duration.ofSeconds(30)
        );
        final var service = new RateLimitService(props, new CaffeineWindowCounterStore(1_000L));

        assertDoesNotThrow(() -> service.enforce(RateLimitRules.PUBLIC_READ, "ip:198.51.100.1"));
        assertDoesNotThrow(() -> service.enforce(RateLimitRules.PUBLIC_READ, "ip:198.51.100.1"));

        final RateLimitedException ex = assertThrows(
                RateLimitedException.class,
                () -> service.enforce(RateLimitRules.PUBLIC_READ, "ip:198.51.100.1")
        );
        assertEquals(429, ex.status.value());
        assertTrue(ex.retryAfterSeconds >= 1 && ex.retryAfterSeconds <= 30);
    }

    @Test
    void bypassesCheckWhenDisabled() {
        final var props = new RateLimitProperties(
                false,
                RateLimitProperties.Store.MEMORY,
                new RateLimitRule(1, Duration.ofSeconds(10)),
                Map.of(RateLimitRules.PUBLIC_READ, new RateLimitRule(1, Duration.ofSeconds(10))),
                1_000L,
                Duration.ofSeconds(30)
        );
        final var service = new RateLimitService(props, new CaffeineWindowCounterStore(1_000L));

        for (int i = 0; i < 5; i++) {
            assertDoesNotThrow(() -> service.enforce(RateLimitRules.PUBLIC_READ, "ip:198.51.100.1"));
        }
    }

    @Test
    void fallsBackToDefaultRuleWhenRuleMissingOrNull() {
        final var props = new RateLimitProperties(
                true,
                RateLimitProperties.Store.MEMORY,
                new RateLimitRule(2, Duration.ofSeconds(20)),
                Map.of(),
                1_000L,
                Duration.ofSeconds(30)
        );
        final var service = new RateLimitService(props, new CaffeineWindowCounterStore(1_000L));

        assertDoesNotThrow(() -> service.enforce(RateLimitRules.LOGIN_IP, "ip:198.51.100.2"));
        assertDoesNotThrow(() -> service.enforce(RateLimitRules.LOGIN_IP, "ip:198.51.100.2"));
        assertThrows(RateLimitedException.class, () -> service.enforce(RateLimitRules.LOGIN_IP, "ip:198.51.100.2"));

        assertDoesNotThrow(() -> service.enforce(null, "u:42"));
        assertDoesNotThrow(() -> service.enforce(null, "u:42"));
        assertThrows(RateLimitedException.class, () -> service.enforce(null, "u:42"));
    }

    @Test
    void isolatesCountersByRuleNameAndSubject() {
        final var props = new RateLimitProperties(
                true,
                RateLimitProperties.Store.MEMORY,
                new RateLimitRule(1, Duration.ofSeconds(20)),
                Map.of(RateLimitRules.PUBLIC_READ, new RateLimitRule(1, Duration.ofSeconds(20))),
                1_000L,
                Duration.ofSeconds(30)
        );
        final var service = new RateLimitService(props, new CaffeineWindowCounterStore(1_000L));

        assertDoesNotThrow(() -> service.enforce(RateLimitRules.PUBLIC_READ, "ip:198.51.100.3"));
        assertThrows(RateLimitedException.class, () -> service.enforce(RateLimitRules.PUBLIC_READ, "ip:198.51.100.3"));

        // Different rule ("default") with the same subject uses an independent counter
        assertDoesNotThrow(() -> service.enforce(null, "ip:198.51.100.3"));
        // Same rule with a different subject uses an independent counter
        assertDoesNotThrow(() -> service.enforce(RateLimitRules.PUBLIC_READ, "ip:198.51.100.4"));
    }
}
