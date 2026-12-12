package org.dsqrwym.langora.site.dto;

import org.jspecify.annotations.Nullable;

public record SiteContactDto(
        String email,
        String phone,
        String addressLine1,
        @Nullable String addressLine2,
        String city,
        @Nullable String stateProvince,
        @Nullable String postalCode,
        String countryCode,
        String timezone
) {
}
