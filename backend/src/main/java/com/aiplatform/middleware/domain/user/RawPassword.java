package com.aiplatform.middleware.domain.user;

public record RawPassword(String value) {

    private static final int MIN_LENGTH = 12;

    public RawPassword {
        if (value == null || value.length() < MIN_LENGTH) {
            throw new IllegalArgumentException(
                "Password must contain at least " + MIN_LENGTH + " characters"
            );
        }
    }

    @Override
    public String toString() {
        return "RawPassword[****]";
    }
}