package com.aiplatform.middleware.domain.shared;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Hashing of the secret tokens sent by email (verification, invitation...).
 *
 * <p>Only the SHA-256 hash of a raw token is stored: the raw value exists in
 * the email link only, so a database leak does not expose usable links.
 * A plain (unsalted) hash is enough because raw tokens are 256 random bits,
 * which cannot be brute-forced.
 */
public final class SecretTokens {

    private SecretTokens() {
    }

    /** SHA-256 of the raw token, hex encoded: the lookup key in the database. */
    public static String hashOf(String rawToken) {
        Objects.requireNonNull(rawToken, "Token is required");
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            // Every JVM must provide SHA-256
            throw new IllegalStateException(e);
        }
    }
}
