package org.dsqrwym.langora.infrastructure.web;

import io.netty.util.NetUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.NonNull;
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

    public static @NonNull String forAudit(final @NonNull HttpServletRequest req) {
        return normalize(req.getRemoteAddr());
    }

    public static @NonNull String forRateLimit(final @NonNull HttpServletRequest req) {
        return toBucketKey(req.getRemoteAddr());
    }

    public static @NonNull String toBucketKey(@Nullable final String ip) {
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
    public static @NonNull String normalize(@Nullable final String ip) {
        final InetAddress inetAddress = parse(ip);
        return inetAddress == null ? UNKNOWN : NetUtil.toAddressString(inetAddress);
    }

    /***
     * Parse the IP address from the request header
     * RFC 4007 not allowed ZoneId %
     * @param ip IP address
     * @return InetAddress
     */
    private static @Nullable InetAddress parse(@Nullable final String ip) {
        if (ip == null || ip.isBlank() || ip.length() > MAX_IP_LENGTH || ip.indexOf('%') >= 0) {
            return null;
        }

        return NetUtil.createInetAddressFromIpAddressString(ip);
    }
}
