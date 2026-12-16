package org.dsqrwym.langora.infrastructure.ratelimit;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

public record RateLimitRule(
        @Positive int limit,
        @NotNull @DurationMin(seconds = 1) Duration window
) {
}
