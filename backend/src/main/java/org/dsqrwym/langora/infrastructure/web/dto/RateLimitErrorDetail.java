package org.dsqrwym.langora.infrastructure.web.dto;

public record RateLimitErrorDetail(int retryAfterSeconds) {
}
