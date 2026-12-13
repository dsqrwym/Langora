package org.dsqrwym.langora.site.service;

import org.dsqrwym.langora.infrastructure.cache.store.CaffeinePublicContentCache;
import org.dsqrwym.langora.infrastructure.jooq.enums.SiteLinkPlatform;
import org.dsqrwym.langora.infrastructure.web.exception.NotFoundException;
import org.dsqrwym.langora.site.dto.SiteDto;
import org.dsqrwym.langora.site.repository.SiteRepository;
import org.dsqrwym.langora.site.repository.SiteRepository.LocalizedTextRow;
import org.dsqrwym.langora.site.repository.SiteRepository.SiteConfigTranslationRow;
import org.dsqrwym.langora.site.repository.SiteRepository.SiteLinkSnapshotRow;
import org.dsqrwym.langora.site.repository.SiteRepository.SiteSnapshotRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SiteServiceTest {

    @Mock
    private SiteRepository repository;

    private CaffeinePublicContentCache cache;
    private SiteService siteService;

    @BeforeEach
    void setUp() {
        cache = new CaffeinePublicContentCache(Duration.ofSeconds(60), 100);
        siteService = new SiteService(repository, cache);
    }

    @Test
    void returnsRequestedLocaleTranslationAndNestedLocalizedFields() {
        given(repository.getSiteSnapshot()).willReturn(Optional.of(sampleSnapshot("zh", sampleTranslations())));

        final SiteDto dto = siteService.getSiteData("es");

        assertEquals("Escuela de Chino Langora", dto.schoolName());
        assertTrue(dto.showHeaderSchoolName());
        assertEquals("Un lugar donde la lengua materna se vive cada semana.", dto.tagline());
        assertEquals("Sábados 10:00 – 14:00", dto.officeHours());

        assertNotNull(dto.logo());
        assertEquals("images/logo.webp", dto.logo().url());
        assertEquals("Logo de Langora", dto.logo().alt());
        assertEquals(628, dto.logo().width());

        assertEquals(40.416775, dto.location().latitude());
        assertEquals(-3.70379, dto.location().longitude());
        assertNull(dto.location().mapUrl());

        assertEquals(2, dto.socialLinks().size());
        assertEquals("WECHAT", dto.socialLinks().getFirst().platform());
        assertNotNull(dto.socialLinks().get(0).qrImage());
        assertEquals("QR WeChat", dto.socialLinks().get(0).qrImage().alt());
        assertEquals("Calendario escolar", dto.socialLinks().get(1).label());
    }

    @Test
    void nullOrUnknownLocaleFallsBackToDefaultLocale() {
        given(repository.getSiteSnapshot()).willReturn(Optional.of(sampleSnapshot("zh", sampleTranslations())));

        final SiteDto whenNull = siteService.getSiteData(null);
        final SiteDto whenUnknown = siteService.getSiteData("fr");

        assertEquals("朗语社周末中文学校", whenNull.schoolName());
        assertEquals("朗语社周末中文学校", whenUnknown.schoolName());
        assertEquals("家长校历", whenUnknown.socialLinks().get(1).label());
    }

    @Test
    void fallsBackToFirstAvailableTranslationWhenDefaultTranslationIsMissing() {
        final List<SiteConfigTranslationRow> onlyEnglish = List.of(
                new SiteConfigTranslationRow("en", "Langora Weekend Chinese School", "Tagline EN", "Demo", "Sat")
        );
        given(repository.getSiteSnapshot()).willReturn(Optional.of(sampleSnapshot("zh", onlyEnglish)));

        final SiteDto dto = siteService.getSiteData("es");

        assertEquals("Langora Weekend Chinese School", dto.schoolName());
    }

    @Test
    void mapsNullableFieldsCleanlyWhenMediaAndCoordinatesAreAbsent() {
        final SiteSnapshotRow minimal = new SiteSnapshotRow(
                "zh",
                "Europe/Madrid",
                false,
                "hello@demo-school.example.org",
                "+34 000 000 000",
                "Calle de la Brisa 18",
                null,
                "Madrid",
                null,
                null,
                "ES",
                null,
                null,
                null,
                null,
                null,
                null,
                List.of(),
                sampleTranslations(),
                List.of(new SiteLinkSnapshotRow(1L, SiteLinkPlatform.WHATSAPP, "https://wa.me/34000000000", "+34 000 000 000", null, null, null, List.of(), List.of()))
        );
        given(repository.getSiteSnapshot()).willReturn(Optional.of(minimal));

        final SiteDto dto = siteService.getSiteData("zh");

        assertNull(dto.logo());
        assertNull(dto.location().latitude());
        assertNull(dto.location().longitude());
        assertNull(dto.location().mapUrl());
        assertNull(dto.socialLinks().getFirst().qrImage());
        assertNull(dto.socialLinks().getFirst().label());
    }

    @Test
    void throwsNotFoundWhenConfigurationOrTranslationsMissing() {
        given(repository.getSiteSnapshot()).willReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> siteService.getSiteData("zh"));

        given(repository.getSiteSnapshot()).willReturn(Optional.of(sampleSnapshot("zh", List.of())));
        assertThrows(NotFoundException.class, () -> siteService.getSiteData("zh"));
    }

    @Test
    void differentLanguagesShareSingleCachedSnapshotAndReloadAfterEviction() {
        given(repository.getSiteSnapshot()).willReturn(Optional.of(sampleSnapshot("zh", sampleTranslations())));

        assertEquals("朗语社周末中文学校", siteService.getSiteData("zh").schoolName());
        assertEquals("Escuela de Chino Langora", siteService.getSiteData("es").schoolName());
        assertEquals("Langora Weekend Chinese School", siteService.getSiteData("en").schoolName());
        assertEquals("朗语社周末中文学校", siteService.getSiteData("fr").schoolName());
        verify(repository, times(1)).getSiteSnapshot();

        cache.evictNamespace(SiteService.SITE_CACHE_NAMESPACE);
        assertEquals("朗语社周末中文学校", siteService.getSiteData("zh").schoolName());
        verify(repository, times(2)).getSiteSnapshot();
    }

    @Test
    void doesNotCacheMissingSiteSnapshot() {
        given(repository.getSiteSnapshot())
                .willReturn(Optional.empty())
                .willReturn(Optional.of(sampleSnapshot("zh", sampleTranslations())));

        assertThrows(NotFoundException.class, () -> siteService.getSiteData("zh"));
        assertEquals("朗语社周末中文学校", siteService.getSiteData("zh").schoolName());
        verify(repository, times(2)).getSiteSnapshot();
    }

    private static List<SiteConfigTranslationRow> sampleTranslations() {
        return List.of(
                new SiteConfigTranslationRow("zh", "朗语社周末中文学校", "让孩子在异乡，也听得懂故乡的故事。", "演示站点", "周六 10:00 – 14:00"),
                new SiteConfigTranslationRow("es", "Escuela de Chino Langora", "Un lugar donde la lengua materna se vive cada semana.", "Sitio demo", "Sábados 10:00 – 14:00"),
                new SiteConfigTranslationRow("en", "Langora Weekend Chinese School", "Where heritage language stays alive.", "Demo site", "Saturdays 10:00 – 14:00")
        );
    }

    private static SiteSnapshotRow sampleSnapshot(
            final String defaultLocale,
            final List<SiteConfigTranslationRow> translations
    ) {
        return new SiteSnapshotRow(
                defaultLocale,
                "Europe/Madrid",
                true,
                "hello@demo-school.example.org",
                "+34 000 000 000",
                "Calle de la Brisa 18",
                "Edificio Norte, Planta 2",
                "Madrid",
                "Madrid",
                "28000",
                "ES",
                new BigDecimal("40.416775"),
                new BigDecimal("-3.703790"),
                null,
                "images/logo.webp",
                628,
                602,
                List.of(
                        new LocalizedTextRow("zh", "朗语社标志"),
                        new LocalizedTextRow("es", "Logo de Langora")
                ),
                translations,
                List.of(
                        new SiteLinkSnapshotRow(
                                1L,
                                SiteLinkPlatform.WECHAT,
                                null,
                                "langora_demo_id",
                                "images/wechat-qr.webp",
                                400,
                                400,
                                List.of(new LocalizedTextRow("zh", "微信二维码"), new LocalizedTextRow("es", "QR WeChat")),
                                List.of()
                        ),
                        new SiteLinkSnapshotRow(
                                2L,
                                SiteLinkPlatform.OTHER,
                                "https://example.org/parents-calendar",
                                null,
                                null,
                                null,
                                null,
                                List.of(),
                                List.of(new LocalizedTextRow("zh", "家长校历"), new LocalizedTextRow("es", "Calendario escolar"))
                        )
                )
        );
    }
}
