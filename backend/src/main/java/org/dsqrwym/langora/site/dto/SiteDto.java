package org.dsqrwym.langora.site.dto;

import org.jspecify.annotations.Nullable;

import java.util.List;

public record SiteDto(
        String schoolName,
        boolean showHeaderSchoolName,
        @Nullable SiteMediaImageDto logo,
        @Nullable String tagline,
        @Nullable String footerText,
        @Nullable String officeHours,
        SiteContactDto contact,
        SiteLocation location,
        List<SiteSocialLinkDto> socialLinks
) {
}
