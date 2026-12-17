package org.dsqrwym.langora.infrastructure.security.captcha;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import org.dsqrwym.langora.infrastructure.util.TextUtils;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "langora.security.captcha")
public record CaptchaProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("https://challenges.cloudflare.com/turnstile/v0/siteverify") String verifyUrl,
        @DefaultValue("") String siteKey,
        @DefaultValue("") String secretKey,
        @DefaultValue("login") String expectedAction,
        @DefaultValue List<String> allowedHostnames,
        @DefaultValue("true") boolean failOpen,
        @DefaultValue("2s") @NotNull @DurationMin(seconds = 1) Duration connectTimeout,
        @DefaultValue("3s") @NotNull @DurationMin(seconds = 1) Duration readTimeout
) {
    private static final String DEFAULT_VERIFY_URL = "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    public CaptchaProperties {
        verifyUrl = TextUtils.defaultIfBlank(verifyUrl, DEFAULT_VERIFY_URL);
        allowedHostnames = List.copyOf(allowedHostnames);
    }

    @AssertTrue(message = "langora.security.captcha.enabled=true requires both site-key and secret-key")
    public boolean isSiteKeyAndSecretKeyPresentWhenEnabled() {
        return !enabled || (StringUtils.hasText(siteKey) && StringUtils.hasText(secretKey));
    }
}
