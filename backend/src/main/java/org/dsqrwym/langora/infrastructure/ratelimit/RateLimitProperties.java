package org.dsqrwym.langora.infrastructure.ratelimit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Map;

@Validated
@ConfigurationProperties(prefix = "langora.rate-limit")
public record RateLimitProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("memory") @NotNull Store store,
        @DefaultValue() @NotNull @Valid RateLimitRule defaultRule,
        Map<@NotNull RateLimitRules, @NotNull @Valid RateLimitRule> rules,
        /* 100 000 ≈ 20+ MB */
        @DefaultValue("100000") @Positive long maxLocalEntries,
        @DefaultValue("30s") @NotNull @DurationMin(seconds = 1) Duration redisDegradedCooldown
) {

    @SuppressWarnings("ConstantValue")
    public RateLimitProperties {
        rules = rules == null ? Map.of() : Map.copyOf(rules);
    }

    public enum Store {
        MEMORY,
        REDIS
    }
}
