package com.aiplatform.middleware.infrastructure.adapter.out.security;

import java.security.SecureRandom;
import java.util.Base64;

import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;

/** 256 random bits, Base64 URL-safe without padding (43 characters). */
public class SecureRandomTokenGenerator implements SecureTokenGenerator {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();

    @Override
    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
