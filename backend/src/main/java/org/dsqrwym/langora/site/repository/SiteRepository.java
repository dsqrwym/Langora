package org.dsqrwym.langora.site.repository;

import lombok.RequiredArgsConstructor;
import org.dsqrwym.langora.infrastructure.jooq.enums.SiteLinkPlatform;
import org.jooq.DSLContext;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.dsqrwym.langora.infrastructure.jooq.Tables.*;
import static org.jooq.Records.mapping;
import static org.jooq.impl.DSL.multiset;
import static org.jooq.impl.DSL.select;

@Repository
@RequiredArgsConstructor
public class SiteRepository {
    private static final short SITE_ID = 1;
    private final DSLContext db;

    public record LocalizedTextRow(
            String localeCode,
            @Nullable String text
    ) {
    }

    public record SiteConfigTranslationRow(
            String localeCode,
            String schoolName,
            @Nullable String tagline,
            @Nullable String footerText,
            @Nullable String officeHours
    ) {
    }

    public record SiteLinkSnapshotRow(
            Long id,
            SiteLinkPlatform platform,
            @Nullable String url,
            @Nullable String handle,
            @Nullable String qrStorageKey,
            @Nullable Integer qrWidth,
            @Nullable Integer qrHeight,
            List<LocalizedTextRow> qrAlts,
            List<LocalizedTextRow> labels
    ) {
    }

    public record SiteSnapshotRow(
            String defaultLocaleCode,
            String timezone,
            Boolean showHeaderSchoolName,
            String publicEmail,
            String publicPhone,
            String addressLine1,
            @Nullable String addressLine2,
            String city,
            @Nullable String stateProvince,
            @Nullable String postalCode,
            String countryCode,
            @Nullable BigDecimal latitude,
            @Nullable BigDecimal longitude,
            @Nullable String mapUrl,
            @Nullable String logoStorageKey,
            @Nullable Integer logoWidth,
            @Nullable Integer logoHeight,
            List<LocalizedTextRow> logoAlts,
            List<SiteConfigTranslationRow> translations,
            List<SiteLinkSnapshotRow> links
    ) {
    }

    public Optional<SiteSnapshotRow> getSiteSnapshot() {
        final var logoMedia = MEDIA_ASSETS.as("logo_media");
        final var logoAlt = MEDIA_ASSET_TRANSLATIONS.as("logo_alt");
        final var qrMedia = MEDIA_ASSETS.as("qr_media");
        final var qrAlt = MEDIA_ASSET_TRANSLATIONS.as("qr_alt");

        return db.select(
                        SITE_CONFIGURATION.DEFAULT_LOCALE_CODE,
                        SITE_CONFIGURATION.TIMEZONE,
                        SITE_CONFIGURATION.SHOW_HEADER_SCHOOL_NAME,
                        SITE_CONFIGURATION.PUBLIC_EMAIL,
                        SITE_CONFIGURATION.PUBLIC_PHONE,
                        SITE_CONFIGURATION.ADDRESS_LINE1,
                        SITE_CONFIGURATION.ADDRESS_LINE2,
                        SITE_CONFIGURATION.CITY,
                        SITE_CONFIGURATION.STATE_PROVINCE,
                        SITE_CONFIGURATION.POSTAL_CODE,
                        SITE_CONFIGURATION.COUNTRY_CODE,
                        SITE_CONFIGURATION.LATITUDE,
                        SITE_CONFIGURATION.LONGITUDE,
                        SITE_CONFIGURATION.MAP_URL,
                        logoMedia.STORAGE_KEY,
                        logoMedia.WIDTH,
                        logoMedia.HEIGHT,
                        // Logo Alt Text
                        multiset(
                                select(logoAlt.LOCALE_CODE, logoAlt.ALT_TEXT)
                                        .from(logoAlt)
                                        .where(logoAlt.MEDIA_ASSET_ID.eq(SITE_CONFIGURATION.LOGO))
                        ).convertFrom(r -> r.map(mapping(LocalizedTextRow::new))),
                        // Site Configuration Translations
                        multiset(
                                select(
                                        SITE_CONFIGURATION_TRANSLATIONS.LOCALE_CODE,
                                        SITE_CONFIGURATION_TRANSLATIONS.SCHOOL_NAME,
                                        SITE_CONFIGURATION_TRANSLATIONS.TAGLINE,
                                        SITE_CONFIGURATION_TRANSLATIONS.FOOTER_TEXT,
                                        SITE_CONFIGURATION_TRANSLATIONS.OFFICE_HOURS
                                )
                                        .from(SITE_CONFIGURATION_TRANSLATIONS)
                                        .join(SITE_LOCALES)
                                        .on(SITE_LOCALES.LOCALE_CODE.eq(SITE_CONFIGURATION_TRANSLATIONS.LOCALE_CODE))
                                        .where(SITE_LOCALES.IS_ACTIVE.isTrue())
                                        .orderBy(SITE_LOCALES.SORT_ORDER.asc(), SITE_LOCALES.LOCALE_CODE.asc())
                        ).convertFrom(r -> r.map(mapping(SiteConfigTranslationRow::new))),
                        // Site links
                        multiset(
                                select(
                                        SITE_LINKS.ID,
                                        SITE_LINKS.PLATFORM,
                                        SITE_LINKS.URL,
                                        SITE_LINKS.HANDLE,
                                        qrMedia.STORAGE_KEY,
                                        qrMedia.WIDTH,
                                        qrMedia.HEIGHT,
                                        // QR Alt Text
                                        multiset(
                                                select(qrAlt.LOCALE_CODE, qrAlt.ALT_TEXT)
                                                        .from(qrAlt)
                                                        .where(qrAlt.MEDIA_ASSET_ID.eq(SITE_LINKS.QR_MEDIA_ID))
                                        ).convertFrom(r -> r.map(mapping(LocalizedTextRow::new))),
                                        // Site Link Translations
                                        multiset(
                                                select(SITE_LINK_TRANSLATIONS.LOCALE_CODE, SITE_LINK_TRANSLATIONS.LABEL)
                                                        .from(SITE_LINK_TRANSLATIONS)
                                                        .where(SITE_LINK_TRANSLATIONS.SITE_LINK_ID.eq(SITE_LINKS.ID))
                                        ).convertFrom(r -> r.map(mapping(LocalizedTextRow::new)))
                                )
                                        .from(SITE_LINKS)
                                        .leftJoin(qrMedia).on(qrMedia.ID.eq(SITE_LINKS.QR_MEDIA_ID))
                                        .where(SITE_LINKS.IS_VISIBLE.isTrue())
                                        .orderBy(SITE_LINKS.SORT_ORDER.asc(), SITE_LINKS.ID.asc())
                        ).convertFrom(r -> r.map(mapping(SiteLinkSnapshotRow::new)))
                )
                .from(SITE_CONFIGURATION)
                .leftJoin(logoMedia).on(logoMedia.ID.eq(SITE_CONFIGURATION.LOGO))
                .where(SITE_CONFIGURATION.ID.eq(SITE_ID))
                .fetchOptional(mapping(SiteSnapshotRow::new));

    }
}
