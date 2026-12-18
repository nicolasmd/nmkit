package com.aiplatform.middleware.infrastructure.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

class Argon2PasswordHasherAdapterTest {

    private final Argon2PasswordHasherAdapter hasher = new Argon2PasswordHasherAdapter();

    @Test
    void hashesWithArgon2idAndOwaspParameters() {
        String hash = hasher.hash("S3cret-password");

        assertThat(hash).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
        assertThat(hash).doesNotContain("S3cret-password");
    }

    @Test
    void producesDifferentHashesForSamePasswordThanksToRandomSalt() {
        assertThat(hasher.hash("S3cret-password"))
            .isNotEqualTo(hasher.hash("S3cret-password"));
    }

    @Test
    void hashCanBeVerifiedAgainstRawPassword() {
        String hash = hasher.hash("S3cret-password");
        Argon2PasswordEncoder verifier = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();

        assertThat(verifier.matches("S3cret-password", hash)).isTrue();
        assertThat(verifier.matches("wrong-password", hash)).isFalse();
    }

    @Test
    void rejectsEmptyPassword() {
        assertThatThrownBy(() -> hasher.hash(""))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> hasher.hash(null))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
