package org.dsqrwym.langora;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisReactiveAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
// Exclude Redis auto configs by default and re-imported conditionally by {@link org.dsqrwym.langora.infrastructure.redis.RedisAutoImportConfig}
@SpringBootApplication(exclude = {
        DataRedisAutoConfiguration.class,
        DataRedisReactiveAutoConfiguration.class,
        DataRedisRepositoriesAutoConfiguration.class
})
@ConfigurationPropertiesScan()
public class LangoraApplication {
    public static void main(String[] args) {
        SpringApplication.run(LangoraApplication.class, args);
    }
}
