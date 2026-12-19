package org.dsqrwym.langora.infrastructure.ratelimit.web;

import jakarta.servlet.DispatcherType;
import org.dsqrwym.langora.auth.jwt.UserJwtAuthenticationToken;
import org.dsqrwym.langora.auth.jwt.UserJwtPayload;
import org.dsqrwym.langora.auth.UserTypes;
import org.dsqrwym.langora.infrastructure.counter.CaffeineWindowCounterStore;
import org.dsqrwym.langora.infrastructure.ratelimit.RateLimitProperties;
import org.dsqrwym.langora.infrastructure.ratelimit.RateLimitRule;
import org.dsqrwym.langora.infrastructure.ratelimit.RateLimitRules;
import org.dsqrwym.langora.infrastructure.ratelimit.RateLimitService;
import org.dsqrwym.langora.infrastructure.web.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerMethod;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RateLimitInterceptorWebTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enforcesPublicReadIpLimitAndReturns429WithRetryAfter() throws Exception {
        final MockMvc mockMvc = createMockMvc(
                new RateLimitRule(5, Duration.ofMinutes(1)),
                Map.of(RateLimitRules.PUBLIC_READ, new RateLimitRule(2, Duration.ofSeconds(30)))
        );

        mockMvc.perform(get("/public/ping").with(req -> {
                    req.setRemoteAddr("198.51.100.10");
                    return req;
                }))
                .andExpect(status().isOk());

        mockMvc.perform(get("/public/ping").with(req -> {
                    req.setRemoteAddr("198.51.100.10");
                    return req;
                }))
                .andExpect(status().isOk());

        mockMvc.perform(get("/public/ping").with(req -> {
                    req.setRemoteAddr("198.51.100.10");
                    return req;
                }))
                .andExpect(status().isTooManyRequests())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"))
                .andExpect(jsonPath("$.data.retryAfterSeconds").isNumber());

        // Different IP keeps its own independent quota
        mockMvc.perform(get("/public/ping").with(req -> {
                    req.setRemoteAddr("198.51.100.11");
                    return req;
                }))
                .andExpect(status().isOk());
    }

    @Test
    void unannotatedEndpointLimitsByPrincipalUserId() throws Exception {
        final MockMvc mockMvc = createMockMvc(
                new RateLimitRule(1, Duration.ofSeconds(30)),
                Map.of()
        );

        setAuthenticatedUser(101L);
        mockMvc.perform(get("/admin/action").with(req -> {
                    req.setRemoteAddr("198.51.100.20");
                    return req;
                }))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/action").with(req -> {
                    req.setRemoteAddr("198.51.100.20");
                    return req;
                }))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));

        // Different user behind the same IP gets their own principal quota
        setAuthenticatedUser(202L);
        mockMvc.perform(get("/admin/action").with(req -> {
                    req.setRemoteAddr("198.51.100.20");
                    return req;
                }))
                .andExpect(status().isOk());
    }

    @Test
    void methodAnnotationOverridesClassAnnotation() throws Exception {
        final MockMvc mockMvc = createMockMvc(
                new RateLimitRule(10, Duration.ofMinutes(1)),
                Map.of(
                        RateLimitRules.PUBLIC_READ, new RateLimitRule(1, Duration.ofSeconds(30)),
                        RateLimitRules.LOGIN_IP, new RateLimitRule(3, Duration.ofSeconds(30))
                )
        );

        // Class-level PUBLIC_READ limit = 1 -> second call fails
        mockMvc.perform(get("/public/ping").with(req -> {
                    req.setRemoteAddr("198.51.100.30");
                    return req;
                }))
                .andExpect(status().isOk());
        mockMvc.perform(get("/public/ping").with(req -> {
                    req.setRemoteAddr("198.51.100.30");
                    return req;
                }))
                .andExpect(status().isTooManyRequests());

        // Method-level LOGIN_IP override limit = 3 -> still allows 3 requests from the same IP
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(get("/public/login-check").with(req -> {
                        req.setRemoteAddr("198.51.100.30");
                        return req;
                    }))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/public/login-check").with(req -> {
                    req.setRemoteAddr("198.51.100.30");
                    return req;
                }))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void skipsNonRequestDispatcherEvenWhenBucketIsExhausted() throws Exception {
        final var props = new RateLimitProperties(
                true,
                RateLimitProperties.Store.MEMORY,
                new RateLimitRule(1, Duration.ofSeconds(30)),
                Map.of(RateLimitRules.PUBLIC_READ, new RateLimitRule(1, Duration.ofSeconds(30))),
                1_000L,
                Duration.ofSeconds(30)
        );
        final var service = new RateLimitService(props, new CaffeineWindowCounterStore(1_000L));
        final var interceptor = new RateLimitInterceptor(service, new JsonMapper());
        final var controller = new PublicSampleController();
        final var handler = new HandlerMethod(controller, PublicSampleController.class.getMethod("ping"));

        // Exhaust the bucket for 198.51.100.40
        service.enforce(RateLimitRules.PUBLIC_READ, "ip:198.51.100.40");

        final var errorDispatch = new MockHttpServletRequest();
        errorDispatch.setDispatcherType(DispatcherType.ERROR);
        errorDispatch.setRemoteAddr("198.51.100.40");

        assertTrue(interceptor.preHandle(errorDispatch, new MockHttpServletResponse(), handler));
    }

    @Test
    void ipScopedEndpointIgnoresAuthenticatedPrincipal() throws Exception {
        final MockMvc mockMvc = createMockMvc(
                new RateLimitRule(5, Duration.ofMinutes(1)),
                Map.of(RateLimitRules.PUBLIC_READ, new RateLimitRule(1, Duration.ofSeconds(30)))
        );

        setAuthenticatedUser(101L);
        mockMvc.perform(get("/public/ping").with(req -> {
                    req.setRemoteAddr("198.51.100.50");
                    return req;
                }))
                .andExpect(status().isOk());

        setAuthenticatedUser(202L);
        mockMvc.perform(get("/public/ping").with(req -> {
                    req.setRemoteAddr("198.51.100.50");
                    return req;
                }))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
    }

    private static MockMvc createMockMvc(
            final RateLimitRule defaultRule,
            final Map<RateLimitRules, RateLimitRule> rules
    ) {
        final var props = new RateLimitProperties(
                true,
                RateLimitProperties.Store.MEMORY,
                defaultRule,
                rules,
                1_000L,
                Duration.ofSeconds(30)
        );
        final var service = new RateLimitService(props, new CaffeineWindowCounterStore(1_000L));
        return MockMvcBuilders
                .standaloneSetup(new PublicSampleController(), new AdminSampleController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .addInterceptors(new RateLimitInterceptor(service, new JsonMapper()))
                .build();
    }

    private static void setAuthenticatedUser(final long userId) {
        final var payload = new UserJwtPayload(
                userId,
                "admin-" + userId,
                "admin" + userId + "@example.org",
                UserTypes.ADMIN,
                List.of("ADMIN"),
                UUID.randomUUID()
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UserJwtAuthenticationToken(payload, null, List.of())
        );
    }

    @RestController
    @RateLimited(RateLimitRules.PUBLIC_READ)
    static class PublicSampleController {
        @GetMapping("/public/ping")
        public String ping() {
            return "ok";
        }

        @RateLimited(RateLimitRules.LOGIN_IP)
        @GetMapping("/public/login-check")
        public String loginCheck() {
            return "ok";
        }
    }

    @RestController
    static class AdminSampleController {
        @GetMapping("/admin/action")
        String action() {
            return "ok";
        }
    }
}
