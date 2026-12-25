package com.aniruddha.loginapp;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Very small in-memory authentication service for the demo login app.
 *
 * The single demo account is configured through environment variables so no
 * real credential is ever committed to the repository:
 *   DEMO_USERNAME (default "demo")
 *   DEMO_PASSWORD (default "demo123" - change it outside local testing)
 *
 * Passwords are compared as SHA-256 digests with a constant-time comparison.
 * Sessions are random tokens kept in memory; restarting the app logs
 * everyone out, which is acceptable for this learning project. In a real
 * three-tier deployment the user records would live in the RDS database.
 */
public class AuthService {

    private final String demoUsername;
    private final byte[] demoPasswordHash;
    private final Map<String, String> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public AuthService() {
        this.demoUsername = envOrDefault("DEMO_USERNAME", "demo");
        this.demoPasswordHash = sha256(envOrDefault("DEMO_PASSWORD", "demo123"));
    }

    /** Returns a new session token on success, or null on bad credentials. */
    public String login(String username, String password) {
        if (username == null || password == null) {
            return null;
        }
        boolean userMatches = MessageDigest.isEqual(
                username.getBytes(StandardCharsets.UTF_8),
                demoUsername.getBytes(StandardCharsets.UTF_8));
        boolean passwordMatches = MessageDigest.isEqual(sha256(password), demoPasswordHash);
        if (!userMatches || !passwordMatches) {
            return null;
        }
        byte[] tokenBytes = new byte[32];
        random.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        sessions.put(token, username);
        return token;
    }

    /** Returns the username for a session token, or null if not logged in. */
    public String usernameForToken(String token) {
        return token == null ? null : sessions.get(token);
    }

    public void logout(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? fallback : value;
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required but unavailable", e);
        }
    }
}
