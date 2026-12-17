package org.dsqrwym.langora.infrastructure.security.captcha.verifier;

import org.jspecify.annotations.Nullable;

public interface CaptchaVerifier {
    boolean enabled();
    // "turnstile" / "none"，给前端排查用
    String provider();
    String siteKey();
    String action();

    /**
     * throw CaptchaException if verify failed
     */
    void verify(@Nullable String token, String remoteIp);
}
