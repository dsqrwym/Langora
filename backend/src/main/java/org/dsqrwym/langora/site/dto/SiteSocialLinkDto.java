package org.dsqrwym.langora.site.dto;

import org.jspecify.annotations.Nullable;

public record SiteSocialLinkDto(
        String platform,
        @Nullable String url,
        @Nullable String handle,
        @Nullable String label,
        @Nullable SiteMediaImageDto qrImage
) {
}
