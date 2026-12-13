package org.dsqrwym.langora.infrastructure.cache.store;

import org.dsqrwym.langora.infrastructure.jooq.enums.SiteLinkPlatform;
import org.dsqrwym.langora.site.repository.SiteRepository.LocalizedTextRow;
import org.dsqrwym.langora.site.repository.SiteRepository.SiteConfigTranslationRow;
import org.dsqrwym.langora.site.repository.SiteRepository.SiteLinkSnapshotRow;
import org.dsqrwym.langora.site.repository.SiteRepository.SiteSnapshotRow;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class RedisPublicContentCacheIT {

    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    private static LettuceConnectionFactory factory;
    private static StringRedisTemplate template;
    private static RedisPublicContentCache cache;

    @BeforeAll
    static void setUp() {
        factory = new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(6379));
        factory.afterPropertiesSet();
        template = new StringRedisTemplate(factory);
        template.afterPropertiesSet();
        cache = new RedisPublicContentCache(
                template,
                new JsonMapper(),
                Duration.ofSeconds(60),
                Duration.ofSeconds(30)
        );
    }

    @AfterAll
    static void tearDown() {
        if (factory != null) {
            factory.destroy();
        }
    }

    @Test
    void cachesSiteSnapshotRoundTripAndEvictsViaVersionIncrement() {
        final AtomicInteger loads = new AtomicInteger();
        final SiteSnapshotRow sample = new SiteSnapshotRow(
                "zh",
                "Europe/Madrid",
                true,
                "hello@demo-school.example.org",
                "+34 000 000 000",
                "Calle de la Brisa 18",
                null,
                "Madrid",
                null,
                "28000",
                "ES",
                new BigDecimal("40.416775"),
                new BigDecimal("-3.703790"),
                null,
                "images/logo.webp",
                628,
                602,
                List.of(new LocalizedTextRow("zh", "校徽")),
                List.of(new SiteConfigTranslationRow("zh", "兰果拉学校", "标语", "页脚", "周六")),
                List.of(new SiteLinkSnapshotRow(
                        1L, SiteLinkPlatform.WECHAT, null, "demo_wx",
                        null, null, null, List.of(), List.of(new LocalizedTextRow("zh", "微信"))
                ))
        );

        final SiteSnapshotRow first = cache.getOrLoad("site", "snapshot", SiteSnapshotRow.class, () -> {
            loads.incrementAndGet();
            return sample;
        });
        final SiteSnapshotRow second = cache.getOrLoad("site", "snapshot", SiteSnapshotRow.class, () -> {
            loads.incrementAndGet();
            return sample;
        });

        assertNotNull(second);
        assertEquals(first, second);
        assertEquals(SiteLinkPlatform.WECHAT, second.links().getFirst().platform());
        assertEquals(1, loads.get());

        cache.evictNamespace("site");
        cache.getOrLoad("site", "snapshot", SiteSnapshotRow.class, () -> {
            loads.incrementAndGet();
            return sample;
        });
        assertEquals(2, loads.get());
    }

    @Test
    void isolatesEvictionAcrossNamespaces() {
        final AtomicInteger siteLoads = new AtomicInteger();
        final AtomicInteger navLoads = new AtomicInteger();

        cache.getOrLoad("isolated-site", "snapshot", String.class, () -> "site-" + siteLoads.incrementAndGet());
        cache.getOrLoad("isolated-nav", "main", String.class, () -> "nav-" + navLoads.incrementAndGet());

        cache.evictNamespace("isolated-site");

        assertEquals("site-2", cache.getOrLoad("isolated-site", "snapshot", String.class, () -> "site-" + siteLoads.incrementAndGet()));
        assertEquals("nav-1", cache.getOrLoad("isolated-nav", "main", String.class, () -> "nav-" + navLoads.incrementAndGet()));
        assertEquals(2, siteLoads.get());
        assertEquals(1, navLoads.get());
    }

    @Test
    void appliesNamespaceAndExplicitTtlInRedis() {
        final var ttlCache = new RedisPublicContentCache(
                template,
                new JsonMapper(),
                Duration.ofSeconds(60),
                Map.of("site-ttl", Duration.ofMinutes(5)),
                Duration.ofSeconds(30)
        );

        assertEquals("site-val", ttlCache.getOrLoad("site-ttl", "snapshot", String.class, () -> "site-val"));
        final Long siteExpire = template.getExpire("langora:cache:public:site-ttl:v0:snapshot");
        assertNotNull(siteExpire);
        assertTrue(siteExpire >= 61L && siteExpire <= 300L);

        assertEquals("short-val", ttlCache.getOrLoad("site-ttl", "short", Duration.ofSeconds(15), String.class, () -> "short-val"));
        final Long shortExpire = template.getExpire("langora:cache:public:site-ttl:v0:short");
        assertNotNull(shortExpire);
        assertTrue(shortExpire >= 1L && shortExpire <= 15L);
    }
}
