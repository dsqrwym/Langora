package org.dsqrwym.langora.site;

import org.dsqrwym.langora.infrastructure.jooq.enums.SiteLinkPlatform;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SiteLinkPlatformRuleTest {

    @Test
    void whatsappNormalizesInternationalPhoneAndEnforcesHttpsHostAllowlist() {
        assertEquals("https://wa.me/34000000000", SiteLinkPlatformRule.WHATSAPP.normalizeUrl("+34 000 000 000"));
        assertTrue(SiteLinkPlatformRule.WHATSAPP.isAllowedUrl("https://wa.me/49123456789"));
        assertTrue(SiteLinkPlatformRule.WHATSAPP.isAllowedUrl("https://api.whatsapp.com/send?phone=34000000000"));
        assertFalse(SiteLinkPlatformRule.WHATSAPP.isAllowedUrl("http://wa.me/49123456789"));
        assertFalse(SiteLinkPlatformRule.WHATSAPP.isAllowedUrl("https://evil.example.com/wa.me"));
        assertNull(SiteLinkPlatformRule.WHATSAPP.normalizeUrl("123"));
    }

    @Test
    void socialHandlesNormalizeAndEnforceCaseInsensitiveHostAllowlist() {
        assertEquals("https://www.instagram.com/langora.school",
                SiteLinkPlatformRule.INSTAGRAM.normalizeUrl("@langora.school"));
        assertEquals("https://www.tiktok.com/@langora_school",
                SiteLinkPlatformRule.TIKTOK.normalizeUrl("langora_school"));
        assertEquals("https://t.me/langora_demo",
                SiteLinkPlatformRule.TELEGRAM.normalizeUrl("@langora_demo"));

        assertTrue(SiteLinkPlatformRule.INSTAGRAM.isAllowedUrl("https://WWW.INSTAGRAM.COM/langora"));
        assertFalse(SiteLinkPlatformRule.INSTAGRAM.isAllowedUrl("https://FAKEINSTAGRAM.com/langora"));
    }

    @Test
    void wechatRejectsUrlsWhileWebsiteAndOtherAcceptAnyHttpsOnly() {
        assertFalse(SiteLinkPlatformRule.WECHAT.isAllowedUrl("https://evil.example.com"));
        assertTrue(SiteLinkPlatformRule.WEBSITE.isAllowedUrl("https://example.org/school"));
        assertTrue(SiteLinkPlatformRule.OTHER.isAllowedUrl("https://example.org/parents-calendar"));
        assertFalse(SiteLinkPlatformRule.OTHER.isAllowedUrl("http://example.org/parents-calendar"));
        assertFalse(SiteLinkPlatformRule.OTHER.isAllowedUrl("javascript:alert(1)"));
    }

    @Test
    void validatesWechatHandlesAndPlatformMetadata() {
        assertTrue(SiteLinkPlatformRule.WECHAT.isValidHandle("langora_demo_id"));
        assertFalse(SiteLinkPlatformRule.WECHAT.isValidHandle("123456"));
        assertFalse(SiteLinkPlatformRule.WECHAT.isValidHandle("ab"));
        assertFalse(SiteLinkPlatformRule.WECHAT.isValidHandle("   "));

        assertTrue(SiteLinkPlatformRule.OTHER.requiresCustomLabel());
        assertFalse(SiteLinkPlatformRule.WEBSITE.requiresCustomLabel());
        assertEquals(SiteLinkPlatformRule.WECHAT, SiteLinkPlatformRule.of(SiteLinkPlatform.WECHAT));
        assertEquals(SiteLinkPlatformRule.Kind.CONTACT_ID, SiteLinkPlatformRule.LINE.kind());
    }
}
