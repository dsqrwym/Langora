package org.dsqrwym.langora.site;

import org.dsqrwym.langora.infrastructure.jooq.enums.SiteLinkPlatform;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public enum SiteLinkPlatformRule {
    WHATSAPP(SiteLinkPlatform.WHATSAPP, Kind.URL, false, Set.of("wa.me", "api.whatsapp.com")),
    TELEGRAM(SiteLinkPlatform.TELEGRAM, Kind.URL, false, Set.of("t.me", "telegram.me")),
    FACEBOOK(SiteLinkPlatform.FACEBOOK, Kind.URL, false, Set.of("facebook.com", "fb.com")),
    INSTAGRAM(SiteLinkPlatform.INSTAGRAM, Kind.URL, false, Set.of("instagram.com")),
    YOUTUBE(SiteLinkPlatform.YOUTUBE, Kind.URL, false, Set.of("youtube.com", "youtu.be")),
    TIKTOK(SiteLinkPlatform.TIKTOK, Kind.URL, false, Set.of("tiktok.com")),
    WECHAT(SiteLinkPlatform.WECHAT, Kind.CONTACT_ID, false, Set.of()),
    XIAOHONGSHU(SiteLinkPlatform.XIAOHONGSHU, Kind.URL, false, Set.of("xiaohongshu.com", "xhslink.com")),
    DOUYIN(SiteLinkPlatform.DOUYIN, Kind.URL, false, Set.of("douyin.com")),
    LINE(SiteLinkPlatform.LINE, Kind.CONTACT_ID, false, Set.of("line.me", "lin.ee")),
    KAKAOTALK(SiteLinkPlatform.KAKAOTALK, Kind.CONTACT_ID, false, Set.of("open.kakao.com", "pf.kakao.com")),
    VK(SiteLinkPlatform.VK, Kind.URL, false, Set.of("vk.com")),
    WEBSITE(SiteLinkPlatform.WEBSITE, Kind.URL, true, Set.of()),
    OTHER(SiteLinkPlatform.OTHER, Kind.URL, true, Set.of());

    public enum Kind {
        URL,
        CONTACT_ID
    }

    private static final Pattern E164_DIGITS = Pattern.compile("^[1-9][0-9]{6,14}$");
    private static final Pattern HANDLE_SIMPLE = Pattern.compile("^@?[A-Za-z0-9._-]{1,64}$");
    private static final Pattern WECHAT_ID = Pattern.compile("^[A-Za-z][-_A-Za-z0-9]{5,19}$");

    private final SiteLinkPlatform dbPlatform;
    private final Kind kind;
    private final boolean allowAnyHttpsHost;
    private final Set<String> allowedHosts;

    SiteLinkPlatformRule(
            SiteLinkPlatform dbPlatform,
            Kind kind,
            boolean allowAnyHttpsHost,
            Set<String> allowedHosts
    ) {
        this.dbPlatform = dbPlatform;
        this.kind = kind;
        this.allowAnyHttpsHost = allowAnyHttpsHost;
        this.allowedHosts = allowedHosts;
    }

    public static SiteLinkPlatformRule of(SiteLinkPlatform platform) {
        for (final SiteLinkPlatformRule rule : values()) {
            if (rule.dbPlatform == platform) {
                return rule;
            }
        }
        return OTHER;
    }

    private static @Nullable String normalizeWhatsApp(String input) {
        if (input.startsWith("https://")) {
            return input;
        }
        final String digits = input.replaceAll("[^0-9]", "");
        if (!E164_DIGITS.matcher(digits).matches()) {
            return null;
        }
        return "https://wa.me/" + digits;
    }

    private static @Nullable String normalizeHandleOrUrl(String input, String prefix) {
        if (input.startsWith("https://")) {
            return input;
        }
        if (!HANDLE_SIMPLE.matcher(input).matches()) {
            return null;
        }
        final String clean = input.startsWith("@") ? input.substring(1) : input;
        return prefix + clean;
    }

    public boolean isAllowedUrl(@Nullable String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return false;
        }
        try {
            final URI uri = URI.create(rawUrl.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                return false;
            }
            final String host = uri.getHost();
            if (host == null || host.isBlank()) {
                return false;
            }
            if (allowAnyHttpsHost) {
                return true;
            }
            if (allowedHosts.isEmpty()) {
                return false;
            }
            final String lowerHost = host.toLowerCase(Locale.ROOT);
            return allowedHosts.stream().anyMatch(allowed ->
                    lowerHost.equals(allowed) || lowerHost.endsWith("." + allowed));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public @Nullable String normalizeUrl(@Nullable String rawInput) {
        if (rawInput == null || rawInput.isBlank()) {
            return null;
        }
        final String trimmed = rawInput.trim();
        final String candidate = switch (this) {
            case WHATSAPP -> normalizeWhatsApp(trimmed);
            case INSTAGRAM -> normalizeHandleOrUrl(trimmed, "https://www.instagram.com/");
            case TIKTOK -> normalizeHandleOrUrl(trimmed, "https://www.tiktok.com/@");
            case TELEGRAM -> normalizeHandleOrUrl(trimmed, "https://t.me/");
            default -> trimmed;
        };
        return isAllowedUrl(candidate) ? candidate : null;
    }

    public boolean isValidHandle(@Nullable String rawHandle) {
        if (rawHandle == null || rawHandle.isBlank()) {
            return false;
        }
        final String trimmed = rawHandle.trim();
        if (this == WECHAT) {
            return WECHAT_ID.matcher(trimmed).matches();
        }
        return trimmed.length() <= 100;
    }

    public boolean requiresCustomLabel() {
        return this == OTHER;
    }

    public SiteLinkPlatform dbPlatform() {
        return dbPlatform;
    }

    public Kind kind() {
        return kind;
    }
}