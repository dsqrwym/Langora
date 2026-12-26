package org.dsqrwym.langora.infrastructure.dev;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

@ConfigurationProperties(prefix = "langora.dev.db")
public record DevDatabaseProperties(
        @DefaultValue("false") boolean resetOnStartup,
        @DefaultValue("false") boolean seedEnabled,
        @DefaultValue({
                "classpath:db/seed/demo_site.sql",
                "classpath:db/seed/demo_content.sql"
        }) List<String> seedLocations
) {
}