package org.dsqrwym.langora.infrastructure.dev;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@Profile("dev")
@Order(3)
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "langora.dev.db",
        name = "seed-enabled",
        havingValue = "true"
)
public class DevDemoSeedRunner implements ApplicationRunner {
    private final DataSource dataSource;
    private final ResourceLoader resourceLoader;
    private final DevDatabaseProperties properties;

    @Override
    public void run(@NonNull ApplicationArguments args) {
        if (properties.seedLocations() == null || properties.seedLocations().isEmpty()) {
            log.info("[DevSeed] No seed locations configured, skipping.");
            return;
        }

        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.setSqlScriptEncoding(StandardCharsets.UTF_8.name());
        populator.setContinueOnError(false);

        int scriptCount = 0;
        for (String location : properties.seedLocations()) {
            Resource resource = resourceLoader.getResource(location);
            if (!resource.exists()) {
                throw new IllegalStateException("[DevSeed] Configured seed script does not exist: " + location);
            }
            populator.addScript(resource);
            scriptCount++;
        }

        log.info("[DevSeed] Executing {} idempotent demo seed script(s)...", scriptCount);
        populator.execute(dataSource);
        log.info("[DevSeed] Demo seed completed.");
    }
}