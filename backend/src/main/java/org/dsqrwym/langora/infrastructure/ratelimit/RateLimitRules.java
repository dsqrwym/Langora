package org.dsqrwym.langora.infrastructure.ratelimit;

import java.util.Locale;

public enum RateLimitRules {
    PUBLIC_READ,
    LOGIN_IP,
    REFRESH_IP,
    REFRESH_SESSION;

    private final String keyName;

    RateLimitRules() {
        this.keyName = name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public String keyName() {
        return keyName;
    }
}
