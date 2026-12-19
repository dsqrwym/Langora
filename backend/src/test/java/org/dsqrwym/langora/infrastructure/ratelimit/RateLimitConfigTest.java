package org.dsqrwym.langora.infrastructure.ratelimit;

import org.dsqrwym.langora.infrastructure.counter.CaffeineWindowCounterStore;
import org.dsqrwym.langora.infrastructure.counter.FallbackWindowCounterStore;
import org.dsqrwym.langora.infrastructure.counter.WindowCounterStore;
import org.dsqrwym.langora.infrastructure.ratelimit.web.RateLimitInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class RateLimitConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class)
            .withBean(JsonMapper.class, JsonMapper::new);

    @Test
    void defaultsToCaffeineWindowCounterStore() {
        contextRunner.run(context -> {
            assertNull(context.getStartupFailure());
            final WindowCounterStore store = context.getBean(RateLimitConfig.RATE_LIMIT_COUNTER_STORE, WindowCounterStore.class);
            assertInstanceOf(CaffeineWindowCounterStore.class, store);
            assertNotNull(context.getBean(RateLimitService.class));
            assertNotNull(context.getBean(RateLimitInterceptor.class));
        });
    }

    @Test
    void disabledRateLimitOmitsInterceptorWhileKeepingService() {
        contextRunner
                .withPropertyValues("langora.rate-limit.enabled=false")
                .run(context -> {
                    assertNull(context.getStartupFailure());
                    assertNotNull(context.getBean(RateLimitService.class));
                    assertTrue(context.getBeansOfType(RateLimitInterceptor.class).isEmpty());
                });
    }

    @Test
    void redisStoreUsesFallbackWindowCounterStore() {
        contextRunner
                .withPropertyValues("langora.rate-limit.store=redis")
                .withBean(StringRedisTemplate.class, () -> mock(StringRedisTemplate.class))
                .run(context -> {
                    assertNull(context.getStartupFailure());
                    final WindowCounterStore store = context.getBean(RateLimitConfig.RATE_LIMIT_COUNTER_STORE, WindowCounterStore.class);
                    assertInstanceOf(FallbackWindowCounterStore.class, store);
                });
    }

    @Test
    void invalidStoreFailsFast() {
        contextRunner
                .withPropertyValues("langora.rate-limit.store=invalid")
                .run(context -> assertNotNull(context.getStartupFailure()));
    }

    @Test
    void bindsEnumRuleMapAndRejectsUnknownOrInvalidRules() {
        contextRunner
                .withPropertyValues(
                        "langora.rate-limit.rules.public-read.limit=15",
                        "langora.rate-limit.rules.public-read.window=45s"
                )
                .run(context -> {
                    assertNull(context.getStartupFailure());
                    final RateLimitProperties props = context.getBean(RateLimitProperties.class);
                    final RateLimitRule rule = props.rules().get(RateLimitRules.PUBLIC_READ);
                    assertNotNull(rule);
                    assertEquals(15, rule.limit());
                    assertEquals(Duration.ofSeconds(45), rule.window());
                });

        contextRunner
                .withPropertyValues(
                        "langora.rate-limit.rules.unknown-rule.limit=10",
                        "langora.rate-limit.rules.unknown-rule.window=10s"
                )
                .run(context -> assertNotNull(context.getStartupFailure()));

        contextRunner
                .withPropertyValues(
                        "langora.rate-limit.rules.public-read.limit=0",
                        "langora.rate-limit.rules.public-read.window=10s"
                )
                .run(context -> assertNotNull(context.getStartupFailure()));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(RateLimitProperties.class)
    @Import(RateLimitConfig.class)
    static class TestConfig {
    }
}
