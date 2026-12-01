package cc.fascinated.monitor.common.web;

import jakarta.servlet.http.HttpServletRequest;
import lombok.experimental.UtilityClass;

/** Reads the client's address and user agent from a request behind proxies. */
@UtilityClass
public class ClientRequestUtils {
    private static final int MAX_USER_AGENT_LENGTH = 512;

    /** Client IP, preferring proxy headers and falling back to the socket address. */
    public static String clientIp(HttpServletRequest request) {
        String cloudflareIp = headerValue(request, "CF-Connecting-IP");
        if (cloudflareIp != null) {
            return cloudflareIp;
        }

        String forwarded = headerValue(request, "X-Forwarded-For");
        if (forwarded != null) {
            String first = forwarded.split(",")[0].trim();
            if (!first.isEmpty()) {
                return first;
            }
        }

        String realIp = headerValue(request, "X-Real-IP");
        if (realIp != null) {
            return realIp;
        }

        return request.getRemoteAddr();
    }

    private static String headerValue(HttpServletRequest request, String name) {
        String value = request.getHeader(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /** The request's user agent, truncated to the stored column length. */
    public static String userAgent(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        if (userAgent == null || userAgent.isBlank()) {
            return null;
        }
        if (userAgent.length() <= MAX_USER_AGENT_LENGTH) {
            return userAgent;
        }
        return userAgent.substring(0, MAX_USER_AGENT_LENGTH);
    }
}
