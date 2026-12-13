package org.dsqrwym.langora.infrastructure.cache;

import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.function.Supplier;

public interface PublicContentCache {
    /**
     * Get or load a value from the cache, use default ttl if not specified namespace ttl
     *
     * @param namespace The namespace of the cache like "site"
     * @param key       The key of the cache in same namespace like "snapshot"
     * @param type      The type of the value for casting
     * @param loader    The supplier to load the value if it is not in the cache
     * @return The value from the cache or the loaded value
     */
    <T> @Nullable T getOrLoad(String namespace, String key, Class<T> type, Supplier<@Nullable T> loader);

    <T> @Nullable T getOrLoad(String namespace, String key, Duration ttl, Class<T> type, Supplier<@Nullable T> loader);

    /**
     * Evict a namespace from the cache to invalidate all entries in it
     *
     * @param namespace The namespace to evict like "site"
     */
    void evictNamespace(String namespace);
}
