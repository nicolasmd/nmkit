package com.aiplatform.middleware.infrastructure.adapter.out.persistence.security;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class LoginAttemptJpaId implements Serializable {

    @Column(name = "key_type", nullable = false, length = 20)
    private String keyType;

    @Column(name = "key_value", nullable = false)
    private String keyValue;

    protected LoginAttemptJpaId() {
    }

    public LoginAttemptJpaId(String keyType, String keyValue) {
        this.keyType = keyType;
        this.keyValue = keyValue;
    }

    public String getKeyType() { return keyType; }
    public String getKeyValue() { return keyValue; }

    @Override
    public boolean equals(Object other) {
        return other instanceof LoginAttemptJpaId id
            && Objects.equals(keyType, id.keyType)
            && Objects.equals(keyValue, id.keyValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(keyType, keyValue);
    }
}
