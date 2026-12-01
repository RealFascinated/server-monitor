package cc.fascinated.monitor.common.security;

import cc.fascinated.monitor.common.exception.impl.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Bearer token parsing and generation shared by the session, invite, reset and API token flows.
 */
public class AuthUtils {
    private static final String BEARER_PREFIX = "Bearer ";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * Extracts the raw value of a Bearer Authorization header.
     *
     * @param authorizationHeader the header to use
     * @return the token string after "Bearer "
     * @throws UnauthorizedException when the header is missing or not a Bearer header
     */
    public static String extractBearerValue(String authorizationHeader) {
        String token = bearerValueOrNull(authorizationHeader);
        if (token == null) {
            throw new UnauthorizedException("Missing or invalid Authorization header");
        }
        return token;
    }

    /**
     * Parses a Bearer token into the UUID it carries.
     *
     * @param authorizationHeader the header to use
     * @return the ingest token
     */
    public static UUID parseBearerToken(String authorizationHeader) {
        try {
            return UUID.fromString(extractBearerValue(authorizationHeader));
        } catch (IllegalArgumentException ex) {
            throw new UnauthorizedException("Invalid ingest token");
        }
    }

    /**
     * The raw session token of the current request, which callers compare against stored session hashes.
     *
     * @param request the request whose Authorization header carries the session token
     * @return the bearer token
     */
    public static String sessionToken(HttpServletRequest request) {
        return extractBearerValue(request.getHeader("Authorization"));
    }

    /**
     * Creates a URL-safe random token for sessions, invites, password resets and API tokens.
     *
     * @param bytes how many random bytes to encode
     * @return the Base64URL encoded token, without padding
     */
    public static String randomToken(int bytes) {
        byte[] token = new byte[bytes];
        SECURE_RANDOM.nextBytes(token);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(token);
    }

    /**
     * Hashes a value with SHA-256 for storage or comparison.
     *
     * @param value the value to hash
     * @return the lowercase hex-encoded hash
     */
    public static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }

    /** @return the bearer token from the header, or null when the header is missing or malformed */
    private static String bearerValueOrNull(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }
}
