package org.dsqrwym.langora.infrastructure.ratelimit;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

public record RateLimitRule(
        @DefaultValue("600") @Positive int limit,
        @DefaultValue("1m") @NotNull @DurationMin(seconds = 1) Duration window
) {
}
