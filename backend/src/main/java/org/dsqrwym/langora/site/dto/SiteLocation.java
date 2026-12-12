package org.dsqrwym.langora.site.dto;

import org.jspecify.annotations.Nullable;

public record SiteLocation(
        @Nullable Double latitude,
        @Nullable Double longitude,
        @Nullable String mapUrl
)   {
}
