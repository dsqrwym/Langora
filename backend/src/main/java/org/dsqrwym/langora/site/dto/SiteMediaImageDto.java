package org.dsqrwym.langora.site.dto;

import org.jspecify.annotations.Nullable;

public record SiteMediaImageDto(
        String url,
        @Nullable String alt,
        @Nullable Integer width,
        @Nullable Integer height
) {
}
