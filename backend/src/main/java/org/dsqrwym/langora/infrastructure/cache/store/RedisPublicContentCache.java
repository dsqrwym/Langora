package org.dsqrwym.langora.infrastructure.cache.store;

import lombok.extern.slf4j.Slf4j;
import org.dsqrwym.langora.infrastructure.cache.PublicContentCache;
import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

@Slf4j
public class RedisPublicContentCache implements PublicContentCache {
    private static final String KEY_PREFIX = "langora:cache:public:";
    private static final long WARN_INTERVAL_NANOS = Duration.ofMinutes(1).toNanos();

    private static final DefaultRedisScript<String> GET_VERSIONED_SCRIPT = new DefaultRedisScript<>("""
            local ver = redis.call('get', KEYS[1])
            if not ver then
                ver = '0'
            end
            local payload = redis.call('get', ARGV[1] .. ver .. ARGV[2])
            if not payload then
                return ver .. ':'
            end
            return ver .. ':' .. payload
            """, String.class);

    private final StringRedisTemplate redis;
    private final JsonMapper jsonMapper;
    private final Duration defaultTtl;
    private final Map<String, Duration> namespaceTtls;
    private final long cooldownNanos;
    private final LongSupplier nanoClock;

    private final AtomicLong degradedUntilNanos = new AtomicLong();
    private final AtomicLong lastWarnNanos = new AtomicLong(Long.MIN_VALUE);

    public RedisPublicContentCache(
            final StringRedisTemplate redis,
            final JsonMapper jsonMapper,
            final Duration defaultTtl,
            final Duration degradedCooldown
    ) {
        this(redis, jsonMapper, defaultTtl, Map.of(), degradedCooldown, System::nanoTime);
    }

    public RedisPublicContentCache(
            final StringRedisTemplate redis,
            final JsonMapper jsonMapper,
            final Duration defaultTtl,
            final Map<String, Duration> namespaceTtls,
            final Duration degradedCooldown
    ) {
        this(redis, jsonMapper, defaultTtl, namespaceTtls, degradedCooldown, System::nanoTime);
    }

    RedisPublicContentCache(
            final StringRedisTemplate redis,
            final JsonMapper jsonMapper,
            final Duration defaultTtl,
            final Duration degradedCooldown,
            final LongSupplier nanoClock
    ) {
        this(redis, jsonMapper, defaultTtl, Map.of(), degradedCooldown, nanoClock);
    }

    RedisPublicContentCache(
            final StringRedisTemplate redis,
            final JsonMapper jsonMapper,
            final Duration defaultTtl,
            final Map<String, Duration> namespaceTtls,
            final Duration degradedCooldown,
            final LongSupplier nanoClock
    ) {
        this.redis = redis;
        this.jsonMapper = jsonMapper;
        this.defaultTtl = defaultTtl;
        this.namespaceTtls = Map.copyOf(namespaceTtls);
        this.cooldownNanos = degradedCooldown.toNanos();
        this.nanoClock = nanoClock;
    }

    @Override
    public <T> @Nullable T getOrLoad(
            final String namespace,
            final String key,
            final Class<T> type,
            final Supplier<@Nullable T> loader
    ) {
        return getOrLoad(namespace, key, namespaceTtls.getOrDefault(namespace, defaultTtl), type, loader);
    }

    @Override
    public <T> @Nullable T getOrLoad(String namespace, String key, Duration ttl, Class<T> type, Supplier<@Nullable T> loader) {
        final long until = degradedUntilNanos.get();
        if (until != 0L && nanoClock.getAsLong() - until < 0L) {
            return loader.get();
        }

        final String verKey = versionKey(namespace);
        final String dataKeyPrefix = KEY_PREFIX + namespace + ":v";
        final String dataKeySuffix = ":" + key;

        final String version;
        try {
            final String raw = redis.execute(GET_VERSIONED_SCRIPT, List.of(verKey), dataKeyPrefix, dataKeySuffix);
            // RedisScript<T> lacks a @Nullable bound Lua nil/pipelining/mocks still return null
            //noinspection ConstantValue
            if (raw == null) {
                return loader.get();
            }
            final int separator = raw.indexOf(':');
            if (separator < 0) {
                log.warn("[PublicContentCache] Unexpected Redis payload format for {}:{}", namespace, key);
                return loader.get();
            }

            version = raw.substring(0, separator);
            final String json = raw.substring(separator + 1);
            if (!json.isEmpty()) {
                try {
                    return jsonMapper.readValue(json, type);
                } catch (final JacksonException ex) {
                    // 例如发版升级改了 record 字段导致旧 JSON 反序列化失败 不触发冷却 当作 miss 回源 DB 并用新结构覆盖
                    log.warn("[PublicContentCache] Failed to deserialize cached value for {}:{} (v{}), reloading: {}",
                            namespace, key, version, ex.getMessage());
                }
            }
        } catch (final RuntimeException ex) {
            degrade("get", ex);
            return loader.get();
        }

        final T loaded = loader.get();
        if (loaded == null) {
            return null;
        }

        try {
            final String serialized = jsonMapper.writeValueAsString(loaded);
            final Duration effectiveTtl = Duration.ofMillis(Math.max(1L, ttl.toMillis()));
            redis.opsForValue().set(dataKeyPrefix + version + dataKeySuffix, serialized, effectiveTtl);
        } catch (final JacksonException ex) {
            log.warn("[PublicContentCache] Failed to serialize cached value for {}:{}: {}",
                    namespace, key, ex.getMessage());
        } catch (final RuntimeException ex) {
            degrade("set", ex);
        }

        return loaded;
    }

    @Override
    public void evictNamespace(String namespace) {
        try {
            redis.opsForValue().increment(versionKey(namespace));
        } catch (final RuntimeException ex) {
            // 失效失败只告警、不抛异常，防止破坏已提交的后台保存事务响应；短 TTL 会兜底自愈
            degrade("evict", ex);
        }
    }

    private static String versionKey(final String namespace) {
        return KEY_PREFIX + namespace + ":ver";
    }

    private void degrade(final String operation, final RuntimeException ex) {
        final long now = nanoClock.getAsLong();
        degradedUntilNanos.set(now + cooldownNanos);

        final long last = lastWarnNanos.get();
        final boolean due = last == Long.MIN_VALUE || now - last >= WARN_INTERVAL_NANOS;
        if (due && lastWarnNanos.compareAndSet(last, now)) {
            log.warn("[PublicContentCache] Redis {} failed; bypassing cache for {}: {}",
                    operation, Duration.ofNanos(cooldownNanos), ex.toString());
        }
    }
}
