package org.dsqrwym.langora.infrastructure.cache;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Map;

@Validated
@ConfigurationProperties(prefix = "langora.cache")
public record CacheProperties(
        @DefaultValue("memory") @NotNull Store store,
        @DefaultValue("60s") @NotNull @DurationMin(seconds = 1) Duration defaultTtl,
        Map<String, @NotNull @DurationMin(seconds = 1) Duration> namespaceTtls,
        @DefaultValue("1000") @Positive long maxLocalEntries,
        @DefaultValue("30s") @NotNull @DurationMin(seconds = 1) Duration redisDegradedCooldown
) {
    @SuppressWarnings("ConstantValue")
    public CacheProperties {
        namespaceTtls = namespaceTtls == null ? Map.of() : Map.copyOf(namespaceTtls);
    }

    public enum Store {
        MEMORY,
        REDIS
    }
}
