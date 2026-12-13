package org.dsqrwym.langora.infrastructure.cache;

import org.dsqrwym.langora.infrastructure.cache.store.CaffeinePublicContentCache;
import org.dsqrwym.langora.infrastructure.cache.store.RedisPublicContentCache;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class CacheConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(CacheConfig.class, PropertiesConfiguration.class);

    @Test
    void defaultsToCaffeineCache() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(PublicContentCache.class))
                    .isInstanceOf(CaffeinePublicContentCache.class);
        });
    }

    @Test
    void switchesToRedisCacheWhenConfigured() {
        runner.withPropertyValues("langora.cache.store=redis")
                .withBean(StringRedisTemplate.class, () -> mock(StringRedisTemplate.class))
                .withBean(JsonMapper.class, JsonMapper::new)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(PublicContentCache.class))
                            .isInstanceOf(RedisPublicContentCache.class);
                });
    }

    @Test
    void failsFastOnInvalidStore() {
        runner.withPropertyValues("langora.cache.store=invalid")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void bindsNamespaceTtls() {
        runner.withPropertyValues(
                        "langora.cache.default-ttl=60s",
                        "langora.cache.namespace-ttls.site=5m"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    final CacheProperties properties = context.getBean(CacheProperties.class);
                    assertThat(properties.defaultTtl()).isEqualTo(Duration.ofSeconds(60));
                    assertThat(properties.namespaceTtls()).containsEntry("site", Duration.ofMinutes(5));
                });
    }

    @Test
    void failsFastOnInvalidNamespaceTtl() {
        runner.withPropertyValues("langora.cache.namespace-ttls.site=0s")
                .run(context -> assertThat(context).hasFailed());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(CacheProperties.class)
    static class PropertiesConfiguration {
    }
}
