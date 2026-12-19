package org.dsqrwym.langora.infrastructure.web.exception;

import org.dsqrwym.langora.infrastructure.web.ErrorCode;
import org.springframework.http.HttpStatus;

import java.time.Duration;

public final class RateLimitedException extends BusinessException {
    public final int retryAfterSeconds;

    public RateLimitedException(final Duration retryAfter) {
        super(HttpStatus.TOO_MANY_REQUESTS, ErrorCode.RATE_LIMITED);
        this.retryAfterSeconds = toRetryAfterSeconds(retryAfter);
    }

    public RateLimitedException(final int retryAfterSeconds) {
        super(HttpStatus.TOO_MANY_REQUESTS, ErrorCode.RATE_LIMITED);
        this.retryAfterSeconds = Math.max(1, retryAfterSeconds);
    }

    public static int toRetryAfterSeconds(final Duration retryAfter) {
        final long millis = retryAfter.toMillis();
        // 纯整数向上取整 (millis + 999) / 1000 等价于 Math.ceil(millis / 1000.0)
        // Ceiling division to whole seconds
        final long calculatedSeconds = (millis + 999L) / 1000L;
        // Least 1s for retryAfterSeconds
        return (int) Math.max(1L, calculatedSeconds);
    }
}
