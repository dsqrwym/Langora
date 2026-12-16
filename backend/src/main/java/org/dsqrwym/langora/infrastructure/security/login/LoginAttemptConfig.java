package org.dsqrwym.langora.infrastructure.security.login;

import org.dsqrwym.langora.infrastructure.counter.CaffeineWindowCounterStore;
import org.dsqrwym.langora.infrastructure.counter.FallbackWindowCounterStore;
import org.dsqrwym.langora.infrastructure.counter.RedisWindowCounterStore;
import org.dsqrwym.langora.infrastructure.counter.WindowCounterStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration(proxyBeanMethods = false)
public class LoginAttemptConfig {
    public static final String LOGIN_ATTEMPT_COUNTER_STORE = "loginAttemptCounterStore";
    private static final String REDIS_KEY_PREFIX = "langora:login_attempt:";

    @Bean(LOGIN_ATTEMPT_COUNTER_STORE)
    @ConditionalOnProperty(
            prefix = "langora.security.login-attempt",
            name = "store",
            havingValue = "memory",
            matchIfMissing = true
    )
    public WindowCounterStore memoryLoginAttemptStore(LoginAttemptProperties properties) {
        return new CaffeineWindowCounterStore(properties.maxLocalEntries());
    }

    @Bean(LOGIN_ATTEMPT_COUNTER_STORE)
    @ConditionalOnProperty(
            prefix = "langora.security.login-attempt",
            name = "store",
            havingValue = "redis"
    )
    public WindowCounterStore redisLoginAttemptStore(StringRedisTemplate redis, LoginAttemptProperties properties) {
        final WindowCounterStore local = new CaffeineWindowCounterStore(properties.maxLocalEntries());
        final WindowCounterStore remote = new RedisWindowCounterStore(redis, REDIS_KEY_PREFIX);

        return new FallbackWindowCounterStore(remote, local, properties.redisDegradedCooldown(), "redis-login-attempt");
    }


    @Bean
    public LoginAttemptService loginAttemptService(
            @Qualifier(LOGIN_ATTEMPT_COUNTER_STORE) WindowCounterStore store,
            LoginAttemptProperties properties
    ) {
        return new LoginAttemptService(store, properties);
    }
}
