package com.aiplatform.middleware.infrastructure.adapter.out.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.aiplatform.middleware.application.port.out.user.UnsubscribeTokenSigner;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Token = {@code base64url(user id) "." base64url(HMAC-SHA256(purpose || user id))}.
 *
 * <p>The purpose prefix keeps a signature made for another feature with the
 * same secret from being accepted here. Changing the secret invalidates every
 * unsubscribe link already sent, so it must stay stable once in production.
 */
public class HmacUnsubscribeTokenSigner implements UnsubscribeTokenSigner {

    static final int MIN_SECRET_LENGTH = 32;

    private static final String ALGORITHM = "HmacSHA256";
    private static final byte[] PURPOSE = "marketing-unsubscribe:".getBytes(StandardCharsets.US_ASCII);
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final SecretKeySpec key;

    public HmacUnsubscribeTokenSigner(String secret) {
        if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalArgumentException(
                "The unsubscribe token secret must contain at least " + MIN_SECRET_LENGTH + " characters"
            );
        }
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    @Override
    public String sign(UserId userId) {
        byte[] id = toBytes(userId.value());
        return ENCODER.encodeToString(id) + "." + ENCODER.encodeToString(mac(id));
    }

    @Override
    public Optional<UserId> verify(String token) {
        if (token == null) {
            return Optional.empty();
        }
        int dot = token.indexOf('.');
        if (dot < 0 || dot != token.lastIndexOf('.')) {
            return Optional.empty();
        }
        try {
            byte[] id = DECODER.decode(token.substring(0, dot));
            byte[] signature = DECODER.decode(token.substring(dot + 1));
            if (id.length != 16 || !MessageDigest.isEqual(mac(id), signature)) {
                return Optional.empty();
            }
            ByteBuffer buffer = ByteBuffer.wrap(id);
            return Optional.of(UserId.from(new UUID(buffer.getLong(), buffer.getLong())));
        } catch (IllegalArgumentException e) {
            // Not Base64
            return Optional.empty();
        }
    }

    private byte[] mac(byte[] id) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            mac.update(PURPOSE);
            return mac.doFinal(id);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 unavailable", e);
        }
    }

    private static byte[] toBytes(UUID uuid) {
        return ByteBuffer.allocate(16)
            .putLong(uuid.getMostSignificantBits())
            .putLong(uuid.getLeastSignificantBits())
            .array();
    }
}
