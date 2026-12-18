package org.dsqrwym.langora.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ClientIpResolverTest {

    @Test
    void normalizeHandlesValidAddressesAndRejectsInvalidInputs() {
        assertEquals("192.0.2.10", ClientIpResolver.normalize("192.0.2.10"));
        assertEquals("192.0.2.1", ClientIpResolver.normalize("::ffff:192.0.2.1"));
        assertEquals(ClientIpResolver.normalize("::1"), ClientIpResolver.normalize("[::1]"));
        assertEquals(ClientIpResolver.normalize("2001:db8::1"), ClientIpResolver.normalize("2001:DB8::1"));

        assertEquals("unknown", ClientIpResolver.normalize(null));
        assertEquals("unknown", ClientIpResolver.normalize("   "));
        assertEquals("unknown", ClientIpResolver.normalize("example.com"));
        assertEquals("unknown", ClientIpResolver.normalize("999.1.1.1"));
        assertEquals("unknown", ClientIpResolver.normalize("fe80::1%eth0"));
        assertEquals("unknown", ClientIpResolver.normalize("1".repeat(48)));
    }

    @Test
    void toBucketKeyAggregatesIpv6ToSlash64WhileKeepingIpv4Intact() {
        final String samePrefixA = ClientIpResolver.toBucketKey("2001:db8:abcd:0001::1");
        final String samePrefixB = ClientIpResolver.toBucketKey("2001:db8:abcd:0001:ffff::99");
        final String differentPrefix = ClientIpResolver.toBucketKey("2001:db8:abcd:0002::1");

        assertEquals(samePrefixA, samePrefixB);
        assertNotEquals(samePrefixA, differentPrefix);

        assertEquals("198.51.100.1", ClientIpResolver.toBucketKey("198.51.100.1"));
        assertNotEquals("198.51.100.1", ClientIpResolver.toBucketKey("198.51.100.2"));
        assertEquals("192.0.2.1", ClientIpResolver.toBucketKey("::ffff:192.0.2.1"));
        assertEquals("unknown", ClientIpResolver.toBucketKey("not-an-ip"));
    }

    @Test
    void forAuditAndForRateLimitExtractAndBucketRemoteAddr() {
        final var ipv4Request = new MockHttpServletRequest();
        ipv4Request.setRemoteAddr("198.51.100.42");
        assertEquals("198.51.100.42", ClientIpResolver.forAudit(ipv4Request));
        assertEquals("198.51.100.42", ClientIpResolver.forRateLimit(ipv4Request));

        final var ipv6RequestA = new MockHttpServletRequest();
        ipv6RequestA.setRemoteAddr("2001:db8:0010:0020::5");
        final var ipv6RequestB = new MockHttpServletRequest();
        ipv6RequestB.setRemoteAddr("2001:db8:0010:0020:1111::99");

        assertNotEquals(ClientIpResolver.forAudit(ipv6RequestA), ClientIpResolver.forAudit(ipv6RequestB));
        assertEquals(ClientIpResolver.forRateLimit(ipv6RequestA), ClientIpResolver.forRateLimit(ipv6RequestB));
    }

    @Test
    void toBucketKeyFastPathsCanonicalIpv4AndFallsBackForNonCanonicalOrInvalid() {
        for (final String ip : new String[]{"0.0.0.0", "255.255.255.255", "10.0.100.200"}) {
            assertSame(ip, ClientIpResolver.toBucketKey(ip));
        }

        for (final String invalid : new String[]{
                "256.0.0.1", "1.2.3", "1.2.3.4.5", "1.2.3.", ".1.2.3", "1..2.3", "1000.0.0.1", "1.2.3.a", " 1.2.3.4 "
        }) {
            assertEquals("unknown", ClientIpResolver.toBucketKey(invalid), () -> "expected unknown for " + invalid);
        }

        for (final String leadingZero : new String[]{"01.2.3.4", "192.168.00.1"}) {
            final String bucket = ClientIpResolver.toBucketKey(leadingZero);
            assertEquals(ClientIpResolver.normalize(leadingZero), bucket);
            assertNotEquals(leadingZero, bucket);
        }
    }
}
