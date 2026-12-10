package org.dsqrwym.langora.infrastructure.dev;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.flyway.autoconfigure.FlywayConfigurationCustomizer;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Slf4j
@Profile("dev")
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
        prefix = "langora.dev.db",
        name = "reset-on-startup",
        havingValue = "true"
)
public class DevFlywayResetConfig {
    @Bean
    public FlywayConfigurationCustomizer devFlywayConfigurationCustomizer() {
        return flyway -> {
            flyway.cleanDisabled(false);
        };
    }

    @Bean
    public FlywayMigrationStrategy devFlywayMigrationStrategy() {
        return flyway -> {
            log.warn("[DevDB] langora.dev.db.reset-on-startup=true -> CLEANING SCHEMA!");
            log.warn("[DevDB] Dropping all objects in Flyway schema and re-migrating...");
            flyway.clean();
            flyway.migrate();
            log.warn("[DevDB] Schema cleaned and re-migrated!");
        };
    }
}
