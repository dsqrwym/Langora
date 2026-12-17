package org.dsqrwym.langora.infrastructure.ratelimit.web;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dsqrwym.langora.auth.jwt.UserJwtPayload;
import org.dsqrwym.langora.infrastructure.ratelimit.RateLimitRules;
import org.dsqrwym.langora.infrastructure.ratelimit.RateLimitService;
import org.dsqrwym.langora.infrastructure.web.ClientIpResolver;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.ConcurrentHashMap;

@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {
    private record ResolvedRule(@Nullable RateLimitRules ruleKey, RateLimitSubject subjectType) {
        private static final ResolvedRule DEFAULT = new ResolvedRule(null, RateLimitSubject.PRINCIPAL);
    }

    private final RateLimitService rateLimitService;

    // Bounded by the fixed set of controller endpoints what Spring MVC reuses the same HandlerMethod instance per mapping
    private final ConcurrentHashMap<HandlerMethod, ResolvedRule> resolvedRules = new ConcurrentHashMap<>();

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
        ResolvedRule resolved = resolvedRules.get(handlerMethod);
        if (resolved == null) {
            resolved = resolvedRules.computeIfAbsent(handlerMethod, h -> {
                RateLimited annotation = h.getMethodAnnotation(RateLimited.class);
                if (annotation == null) {
                    annotation = h.getBeanType().getAnnotation(RateLimited.class);
                }
                return annotation != null
                        ? new ResolvedRule(annotation.value(), annotation.subject())
                        // Without annotation, use userId as default
                        : ResolvedRule.DEFAULT;
            });
        }
        rateLimitService.enforce(
                resolved.ruleKey(),
                resolveSubject(resolved.subjectType(), request)
        );
        return true;
    }

    private static String resolveSubject(final RateLimitSubject subjectType, final HttpServletRequest request) {
        return switch (subjectType) {
            case IP -> "ip:" + ClientIpResolver.forRateLimit(request);
            case PRINCIPAL -> {
                final UserJwtPayload principal = currentPrincipal();
                yield principal != null
                        ? "u:" + principal.userId()
                        : "ip:" + ClientIpResolver.forRateLimit(request);
            }
            case SESSION -> {
                final UserJwtPayload principal = currentPrincipal();
                yield principal != null
                        ? "s:" + principal.sessionId()
                        : "ip:" + ClientIpResolver.forRateLimit(request);
            }
        };
    }

    private static @Nullable UserJwtPayload currentPrincipal() {
        final Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getPrincipal() instanceof UserJwtPayload principal)
                ? principal
                : null;
    }
}
