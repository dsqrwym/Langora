package org.dsqrwym.langora.infrastructure.security.captcha;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.jspecify.annotations.Nullable;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TurnstileResponse(
        boolean success,
        @Nullable String hostname,
        @Nullable String action,
        @JsonProperty("error-codes") @Nullable List<String> errorCodes
) {
}
