package org.dsqrwym.langora.infrastructure.ratelimit;

import org.dsqrwym.langora.infrastructure.counter.CaffeineWindowCounterStore;
import org.dsqrwym.langora.infrastructure.counter.FallbackWindowCounterStore;
import org.dsqrwym.langora.infrastructure.counter.RedisWindowCounterStore;
import org.dsqrwym.langora.infrastructure.counter.WindowCounterStore;
import org.dsqrwym.langora.infrastructure.ratelimit.web.RateLimitInterceptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
public class RateLimitConfig {
    public static final String RATE_LIMIT_COUNTER_STORE = "rateLimitCounterStore";
    private static final String REDIS_KEY_PREFIX = "langora:rl:";

    @Bean(RATE_LIMIT_COUNTER_STORE)
    @ConditionalOnProperty(
            prefix = "langora.rate-limit",
            name = "store",
            havingValue = "memory",
            matchIfMissing = true
    )
    public WindowCounterStore memoryRateLimitStore(RateLimitProperties properties) {
        return new CaffeineWindowCounterStore(properties.maxLocalEntries());
    }

    @Bean(RATE_LIMIT_COUNTER_STORE)
    @ConditionalOnProperty(
            prefix = "langora.rate-limit",
            name = "store",
            havingValue = "redis"
    )
    public WindowCounterStore redisRateLimitStore(
            final StringRedisTemplate redis,
            final RateLimitProperties properties
    ) {
        final WindowCounterStore local = new CaffeineWindowCounterStore(properties.maxLocalEntries());
        final WindowCounterStore remote = new RedisWindowCounterStore(redis, REDIS_KEY_PREFIX);
        return new FallbackWindowCounterStore(remote, local, properties.redisDegradedCooldown(), "redis-rate-limit");
    }

    @Bean
    public RateLimitService rateLimitService(
            @Qualifier(RATE_LIMIT_COUNTER_STORE) final WindowCounterStore store,
            final RateLimitProperties properties
    ) {
        return new RateLimitService(properties, store);
    }

    @Bean
    @ConditionalOnProperty(prefix = "langora.rate-limit", name = "enabled", havingValue = "true", matchIfMissing = true)
    public RateLimitInterceptor rateLimitInterceptor(final RateLimitService rateLimitService, final JsonMapper jsonMapper) {
        return new RateLimitInterceptor(rateLimitService, jsonMapper);
    }
}
