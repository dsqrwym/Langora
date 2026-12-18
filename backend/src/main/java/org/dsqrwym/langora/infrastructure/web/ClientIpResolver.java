package org.dsqrwym.langora.infrastructure.web;

import io.netty.util.NetUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.Arrays;

public final class ClientIpResolver {
    private static final String UNKNOWN = "unknown";
    /**
     * Max length of the IP address is 45 in standard Ipv4/IPv6 format, including [] so 47
     */
    private static final int MAX_IP_LENGTH = 47;

    private ClientIpResolver() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static String forAudit(final HttpServletRequest req) {
        return normalize(req.getRemoteAddr());
    }

    public static String forRateLimit(final HttpServletRequest req) {
        return toBucketKey(req.getRemoteAddr());
    }

    public static String toBucketKey(final @Nullable String ip) {
        // Hot path, standard dotted-decimal IPv4 needs no InetAddress parsing or String allocation
        if (ip != null && isCanonicalIpv4(ip)) {
            return ip;
        }

        final InetAddress inetAddress = parse(ip);
        if (inetAddress == null) {
            return UNKNOWN;
        }
        if (inetAddress instanceof Inet4Address) {
            return inetAddress.getHostAddress();
        }

        // IPv6
        final byte[] bytes = inetAddress.getAddress();
        Arrays.fill(bytes, 8, 16, (byte) 0);
        return NetUtil.bytesToIpAddress(bytes) + "/64";
    }

    /**
     * Normalize the IP address
     * Inet4Address results are identical to InetAddress.getHostAddress()
     * Inet6Address results adhere to rfc 5952 section 4
     *
     * @param ip IP address
     * @return The String representation of an InetAddress or "unknown" if the input is null or invalid
     */
    public static String normalize(final @Nullable String ip) {
        final InetAddress inetAddress = parse(ip);
        return inetAddress == null ? UNKNOWN : NetUtil.toAddressString(inetAddress);
    }

    /***
     * Parse the IP address from the request header
     * RFC 4007 not allowed ZoneId %
     * @param ip IP address
     * @return InetAddress
     */
    private static @Nullable InetAddress parse(final @Nullable String ip) {
        if (ip == null || ip.isBlank() || ip.length() > MAX_IP_LENGTH || ip.indexOf('%') >= 0) {
            return null;
        }

        return NetUtil.createInetAddressFromIpAddressString(ip);
    }

    /**
     * Strictly matches canonical dotted-decimal IPv4
     * Non-canonical or ambiguous inputs return false and fall back to {@link #parse}
     */
    private static boolean isCanonicalIpv4(final String ip) {
        final int len = ip.length();
        if (len < 7 || len > 15) {
            return false;
        }

        int dots = 0;
        int segmentLen = 0;
        int value = 0;

        for (int i = 0; i < len; i++) {
            final char c = ip.charAt(i);
            if (c == '.') {
                if (segmentLen == 0 || dots == 3) {
                    return false;
                }
                dots++;
                segmentLen = 0;
                value = 0;
            } else if (c >= '0' && c <= '9') {
                if (segmentLen == 1 && value == 0) {
                    // Reject leading zeros (e.g. "00", "01"); standalone "0" is allowed.
                    return false;
                }
                if (segmentLen == 3) {
                    return false;
                }
                value = value * 10 + (c - '0');
                if (value > 255) {
                    return false;
                }
                segmentLen++;
            } else {
                return false;
            }
        }

        return dots == 3 && segmentLen > 0;
    }
}
