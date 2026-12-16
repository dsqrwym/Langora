package org.dsqrwym.langora.infrastructure.ratelimit.web;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
public class RateLimitWebConfig implements WebMvcConfigurer {
    private final ObjectProvider<RateLimitInterceptor> interceptorProvider;

    @Override
    public void addInterceptors(@NonNull final InterceptorRegistry registry) {
        interceptorProvider.ifAvailable(interceptor ->
                registry.addInterceptor(interceptor)
                        .addPathPatterns("/**")
        );
    }
}
