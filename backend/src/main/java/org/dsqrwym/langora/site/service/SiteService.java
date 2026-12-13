package org.dsqrwym.langora.site.service;

import lombok.RequiredArgsConstructor;
import org.dsqrwym.langora.infrastructure.cache.PublicContentCache;
import org.dsqrwym.langora.infrastructure.web.exception.NotFoundException;
import org.dsqrwym.langora.site.dto.*;
import org.dsqrwym.langora.site.repository.SiteRepository;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SiteService {
    public static final String SITE_CACHE_NAMESPACE = "site";
    private static final String SITE_SNAPSHOT_KEY = "snapshot";
    private final SiteRepository repository;
    private final PublicContentCache publicContentCache;

    public SiteDto getSiteData(@Nullable String lang) {
        final SiteRepository.SiteSnapshotRow snapshot = publicContentCache.getOrLoad(
                SITE_CACHE_NAMESPACE,
                SITE_SNAPSHOT_KEY,
                SiteRepository.SiteSnapshotRow.class,
                () -> repository.getSiteSnapshot()
                        .filter(row -> !row.translations().isEmpty())
                        .orElse(null)
        );

        if (snapshot == null) {
            throw new NotFoundException();
        }

        final String defaultLocale = snapshot.defaultLocaleCode();
        final String targetLocale = lang != null ? lang : defaultLocale;

        final SiteRepository.SiteConfigTranslationRow translation = snapshot.translations().stream()
                .filter(row -> row.localeCode().equalsIgnoreCase(targetLocale))
                .findFirst()
                .or(() -> snapshot.translations().stream()
                        .filter(row -> row.localeCode().equalsIgnoreCase(defaultLocale))
                        .findFirst())
                .orElse(snapshot.translations().getFirst());

        final SiteMediaImageDto logo = toMediaImage(
                snapshot.logoStorageKey(),
                snapshot.logoWidth(),
                snapshot.logoHeight(),
                snapshot.logoAlts(),
                targetLocale,
                defaultLocale
        );

        final SiteContactDto contact = new SiteContactDto(
                snapshot.publicEmail(),
                snapshot.publicPhone(),
                snapshot.addressLine1(),
                snapshot.addressLine2(),
                snapshot.city(),
                snapshot.stateProvince(),
                snapshot.postalCode(),
                snapshot.countryCode(),
                snapshot.timezone()
        );

        final SiteLocation location = new SiteLocation(
                snapshot.latitude() != null ? snapshot.latitude().doubleValue() : null,
                snapshot.longitude() != null ? snapshot.longitude().doubleValue() : null,
                snapshot.mapUrl()
        );

        final List<SiteSocialLinkDto> socialLinks = snapshot.links().stream()
                .map(link -> new SiteSocialLinkDto(
                        link.platform().getLiteral(),
                        link.url(),
                        link.handle(),
                        pickText(link.labels(), targetLocale, defaultLocale),
                        toMediaImage(
                                link.qrStorageKey(),
                                link.qrWidth(),
                                link.qrHeight(),
                                link.qrAlts(),
                                targetLocale,
                                defaultLocale
                        )
                ))
                .toList();

        return new SiteDto(
                translation.schoolName(),
                snapshot.showHeaderSchoolName(),
                logo,
                translation.tagline(),
                translation.footerText(),
                translation.officeHours(),
                contact,
                location,
                socialLinks
        );
    }

    private static @Nullable SiteMediaImageDto toMediaImage(
            @Nullable final String storageKey,
            @Nullable final Integer width,
            @Nullable final Integer height,
            final List<SiteRepository.LocalizedTextRow> alts,
            final String targetLocale,
            final String defaultLocale
    ) {
        if (storageKey == null) {
            return null;
        }

        return new SiteMediaImageDto(storageKey, pickText(alts, targetLocale, defaultLocale), width, height);
    }

    private static @Nullable String pickText(
            final List<SiteRepository.LocalizedTextRow> rows,
            final String targetLocale,
            final String defaultLocale
    ) {
        return rows.stream()
                .filter(row -> row.localeCode().equalsIgnoreCase(targetLocale) && row.text() != null)
                .map(SiteRepository.LocalizedTextRow::text)
                .findFirst()
                .or(() -> rows.stream()
                        .filter(row -> row.localeCode().equalsIgnoreCase(defaultLocale) && row.text() != null)
                        .map(SiteRepository.LocalizedTextRow::text)
                        .findFirst())
                .orElse(null);
    }
}
