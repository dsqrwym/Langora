package org.dsqrwym.langora.infrastructure.ratelimit.web;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dsqrwym.langora.auth.jwt.UserJwtPayload;
import org.dsqrwym.langora.infrastructure.ratelimit.RateLimitService;
import org.dsqrwym.langora.infrastructure.web.ClientIpResolver;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@NullMarked
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {
    private final RateLimitService rateLimitService;

    @Override
    public boolean preHandle(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final Object handler
    ) {
        // Ignore non-REQUEST dispatcher types
        if (request.getDispatcherType() != DispatcherType.REQUEST) {
            return true;
        }
        // Ignore non-HandlerMethod handlers
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        // Extract @RateLimited annotation
        RateLimited annotation = handlerMethod.getMethodAnnotation(RateLimited.class);
        if (annotation == null) {
            annotation = handlerMethod.getBeanType().getAnnotation(RateLimited.class);
        }

        final RateLimitSubject subjectType = annotation != null
                ? annotation.subject()
                // Without annotation, use userId as default
                : RateLimitSubject.PRINCIPAL;

        rateLimitService.enforce(
                annotation != null ? annotation.value() : null,
                resolveSubject(subjectType, request)
        );
        return true;
    }

    private static String resolveSubject(final RateLimitSubject subjectType, final HttpServletRequest request) {
        final Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        final UserJwtPayload principal = (auth != null && auth.getPrincipal() instanceof UserJwtPayload p)
                ? p
                : null;

        return switch (subjectType) {
            case IP -> "ip:" + ClientIpResolver.forRateLimit(request);
            case PRINCIPAL -> principal != null
                    ? "u:" + principal.userId()
                    : "ip:" + ClientIpResolver.forRateLimit(request);
            case SESSION -> principal != null
                    ? "s:" + principal.sessionId()
                    : "ip:" + ClientIpResolver.forRateLimit(request);
        };
    }
}
