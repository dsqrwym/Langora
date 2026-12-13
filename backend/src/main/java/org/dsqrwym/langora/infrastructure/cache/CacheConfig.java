package org.dsqrwym.langora.infrastructure.cache;

import org.dsqrwym.langora.infrastructure.cache.store.CaffeinePublicContentCache;
import org.dsqrwym.langora.infrastructure.cache.store.RedisPublicContentCache;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
public class CacheConfig {
    @Bean
    @ConditionalOnProperty(
            prefix = "langora.cache",
            name = "store",
            havingValue = "memory",
            matchIfMissing = true
    )
    public PublicContentCache caffeinePublicContentCache(final CacheProperties properties) {
        return new CaffeinePublicContentCache(properties.defaultTtl(), properties.namespaceTtls(), properties.maxLocalEntries());
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "langora.cache",
            name = "store",
            havingValue = "redis"
    )
    public PublicContentCache redisPublicContentCache(
            final StringRedisTemplate redis,
            final JsonMapper jsonMapper,
            final CacheProperties properties
    ) {
        return new RedisPublicContentCache(
                redis,
                jsonMapper,
                properties.defaultTtl(),
                properties.namespaceTtls(),
                properties.redisDegradedCooldown()
        );
    }
}
