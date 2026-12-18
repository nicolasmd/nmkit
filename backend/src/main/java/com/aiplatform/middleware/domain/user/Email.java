package com.aiplatform.middleware.domain.user;

import java.util.Locale;
import java.util.Objects;

public record Email(String value) {

    public Email {
        Objects.requireNonNull(value, "Email is required");

        String normalizedValue = value.trim();

        if (
            normalizedValue.isEmpty()
            || !normalizedValue.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$"
            )
        ) {
            throw new IllegalArgumentException("Invalid email");
        }

        value = normalizedValue.toLowerCase(Locale.ROOT);
    }
}