package org.dsqrwym.langora.infrastructure.cache.store;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.github.benmanes.caffeine.cache.Ticker;
import org.dsqrwym.langora.infrastructure.cache.PublicContentCache;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

public class CaffeinePublicContentCache implements PublicContentCache {
    private record TimedEntry(Object value, Duration ttl) {
    }

    private final Duration defaultTtl;
    private final Map<String, Duration> namespaceTtls;
    private final Cache<String, TimedEntry> cache;
    private final ConcurrentHashMap<String, AtomicLong> namespaceVersions = new ConcurrentHashMap<>();

    public CaffeinePublicContentCache(final Duration ttl, final long maxEntries) {
        this(ttl, maxEntries, Ticker.systemTicker());
    }

    public CaffeinePublicContentCache(
            final Duration defaultTtl,
            final Map<String, Duration> namespaceTtls,
            final long maxEntries
    ) {
        this(defaultTtl, namespaceTtls, maxEntries, Ticker.systemTicker());
    }

    CaffeinePublicContentCache(final Duration defaultTtl, final long maxEntries, final Ticker ticker) {
        this(defaultTtl, Map.of(), maxEntries, ticker);
    }

    CaffeinePublicContentCache(
            final Duration defaultTtl,
            final Map<String, Duration> namespaceTtls,
            final long maxEntries,
            final Ticker ticker
    ) {
        this.defaultTtl = defaultTtl;
        this.namespaceTtls = Map.copyOf(namespaceTtls);
        this.cache = Caffeine.newBuilder()
                .maximumSize(maxEntries)
                .expireAfter(Expiry.writing((String key, TimedEntry entry) -> entry.ttl()))
                .ticker(ticker)
                .build();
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
    public <T> @Nullable T getOrLoad(String namespace, String key, final Duration ttl, Class<T> type, Supplier<@Nullable T> loader) {
        final AtomicLong namespaceVersion = namespaceVersions.get(namespace);
        final long version = namespaceVersion != null ? namespaceVersion.get() : 0L;

        final String cacheKey = namespace + ":v" + version + ":" + key;

        final TimedEntry entry = cache.asMap().computeIfAbsent(cacheKey, ignored -> {
            final T loaded = loader.get();
            return loaded == null ? null : new TimedEntry(loaded, ttl);
        });
        return entry == null ? null : type.cast(entry.value());
    }

    @Override
    public void evictNamespace(String namespace) {
        namespaceVersions.computeIfAbsent(namespace, ignored -> new AtomicLong(0L)).getAndIncrement();
    }
}
