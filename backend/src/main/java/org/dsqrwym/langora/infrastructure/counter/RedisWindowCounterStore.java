package org.dsqrwym.langora.infrastructure.counter;

import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.List;


public final class RedisWindowCounterStore implements WindowCounterStore {
    private static final RedisScript<String> INCREMENT_SCRIPT = new DefaultRedisScript<>("""
            local count = redis.call('incr', KEYS[1])
            local ttl = redis.call('pttl', KEYS[1])
            if ttl < 0 then
                ttl = tonumber(ARGV[1])
                redis.call('pexpire', KEYS[1], ttl)
            end
            return tostring(count) .. ':' .. tostring(ttl)
            """, String.class);

    private static final RedisScript<String> INSPECT_SCRIPT = new DefaultRedisScript<>("""
            local count = redis.call('get', KEYS[1])
            if not count then
                return nil
            end
            return count .. ':' .. tostring(redis.call('pttl', KEYS[1]))
            """, String.class);

    private static final RedisScript<String> TRY_ACQUIRE_SCRIPT = new DefaultRedisScript<>("""
            local current = tonumber(redis.call('get', KEYS[1]))
            local limit = tonumber(ARGV[1])
            if current and current >= limit then
                local ttl = redis.call('pttl', KEYS[1])
                if ttl < 0 then
                    ttl = tonumber(ARGV[2])
                    redis.call('pexpire', KEYS[1], ttl)
                end
                return tostring(limit + 1) .. ':' .. tostring(ttl)
            end
            local count = redis.call('incr', KEYS[1])
            local ttl = redis.call('pttl', KEYS[1])
            if ttl < 0 then
                ttl = tonumber(ARGV[2])
                redis.call('pexpire', KEYS[1], ttl)
            end
            return tostring(count) .. ':' .. tostring(ttl)
            """, String.class);

    private final StringRedisTemplate redis;
    private final String keyPrefix;

    public RedisWindowCounterStore(final StringRedisTemplate redis, final String keyPrefix) {
        this.redis = redis;
        this.keyPrefix = keyPrefix;
    }

    @Override
    public WindowCount inspect(String key) {
        return parse(redis.execute(INSPECT_SCRIPT, List.of(keyPrefix + key)));
    }

    @Override
    public WindowCount increment(String key, Duration window) {
        final String payload = redis.execute(INCREMENT_SCRIPT, List.of(keyPrefix + key), Long.toString(Math.max(1L, window.toMillis())));
        // RedisScript<T> lacks a @Nullable bound Lua nil/pipelining/mocks still return null
        //noinspection ConstantValue
        if (payload == null || payload.isEmpty()) {
            throw new IllegalStateException("Redis counter increment script returned empty payload");
        }

        return parse(payload);
    }

    @Override
    public WindowCount tryAcquire(String key, int limit, Duration window) {
        final String payload = redis.execute(
                TRY_ACQUIRE_SCRIPT,
                List.of(keyPrefix + key),
                Integer.toString(limit),
                Long.toString(Math.max(1L, window.toMillis()))
        );

        // RedisScript<T> lacks a @Nullable bound; Lua nil / pipelining / mocks can still return null.
        //noinspection ConstantValue
        if (payload == null || payload.isEmpty()) {
            throw new IllegalStateException("Redis counter tryAcquire script returned empty payload");
        }

        return parse(payload);
    }

    @Override
    public void reset(String key) {
        redis.delete(keyPrefix + key);
    }

    private static WindowCount parse(final @Nullable String value) {
        if (value == null || value.isBlank()) {
            return WindowCount.EMPTY;
        }
        final int separator = value.indexOf(':');

        if (separator < 0) {
            throw new IllegalStateException("Unexpected counter payload: " + value);
        }

        final long count = Long.parseLong(value, 0, separator, 10);
        final long ttlMillis = Long.parseLong(value, separator + 1, value.length(), 10);

        return new WindowCount(count, Duration.ofMillis(Math.max(0L, ttlMillis)));
    }
}
