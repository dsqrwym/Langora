package org.dsqrwym.langora.infrastructure.redis;

import org.springframework.boot.autoconfigure.condition.AnyNestedCondition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@Conditional(RedisAutoImportConfig.AnyRedisStoreCondition.class)
@Import(DataRedisAutoConfiguration.class)
public class RedisAutoImportConfig {
    static final class AnyRedisStoreCondition extends AnyNestedCondition {
        AnyRedisStoreCondition() {
            super(ConfigurationPhase.PARSE_CONFIGURATION);
        }

        @ConditionalOnProperty(prefix = "langora.cache", name = "store", havingValue = "redis")
        static class CacheRedis {}

        @ConditionalOnProperty(prefix = "langora.rate-limit", name = "store", havingValue = "redis")
        static class RateLimitRedis {}

        @ConditionalOnProperty(prefix = "langora.security.login-attempt", name = "store", havingValue = "redis")
        static class LoginAttemptRedis {}
    }
}
