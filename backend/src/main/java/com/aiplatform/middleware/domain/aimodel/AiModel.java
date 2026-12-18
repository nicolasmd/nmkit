package com.aiplatform.middleware.domain.aimodel;

import java.time.Instant;
import java.util.Objects;

public final class AiModel {

    private static final int MAX_LENGTH = 255;

    private final AiModelId id;
    private String name;
    private AiProvider provider;
    private String identifier;
    private AiModelStatus status;
    private final Instant createdAt;
    private Instant updatedAt;

    private AiModel(
        AiModelId id,
        AiProvider provider,
        String name,
        String identifier,
        AiModelStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.provider = validateProvider(provider);
        this.name = validateName(name);
        this.identifier = validateIdentifier(identifier);
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static AiModel create(
        AiProvider provider,
        String name,
        String identifier,
        Instant now
    ) {
        return new AiModel(
            AiModelId.generate(),
            provider,
            name,
            identifier,
            AiModelStatus.ACTIVE,
            now,
            now
        );
    }

    public void rename(String newName, Instant now) {
        Objects.requireNonNull(now);

        String validatedName = validateName(newName);

        if (this.name.equals(validatedName)) {
            return;
        }

        this.name = validatedName;
        this.updatedAt = now;
    }

    public void changeIdentifier(String newIdentifier, Instant now) {
        Objects.requireNonNull(now);

        String validatedIdentifier = validateIdentifier(newIdentifier);

        if (this.identifier.equals(validatedIdentifier)) {
            return;
        }

        this.identifier = validatedIdentifier;
        this.updatedAt = now;
    }

    public void changeProvider(AiProvider newProvider, Instant now) {
        Objects.requireNonNull(now);

        AiProvider validatedProvider = validateProvider(newProvider);

        if (this.provider == validatedProvider) {
            return;
        }

        this.provider = validatedProvider;
        this.updatedAt = now;
    }

    public void activate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == AiModelStatus.ACTIVE) {
            return;
        }

        this.status = AiModelStatus.ACTIVE;
        this.updatedAt = now;
    }

    public void deactivate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == AiModelStatus.INACTIVE) {
            return;
        }

        this.status = AiModelStatus.INACTIVE;
        this.updatedAt = now;
    }

    public AiModelId getId() {
        return this.id;
    }

    public AiProvider getProvider() {
        return this.provider;
    }

    public String getName() {
        return this.name;
    }

    public String getIdentifier() {
        return this.identifier;
    }

    public AiModelStatus getStatus() {
        return this.status;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    public boolean isActive() {
        return this.status == AiModelStatus.ACTIVE;
    }

    private static AiProvider validateProvider(AiProvider provider) {
        return Objects.requireNonNull(
            provider,
            "AI model provider is required"
        );
    }

    private static String validateName(String name) {
        return validateText(name, "AI model name");
    }

    private static String validateIdentifier(String identifier) {
        return validateText(identifier, "AI model identifier");
    }

    private static String validateText(String value, String label) {
        Objects.requireNonNull(value, label + " is required");

        String normalizedValue = value.trim();

        if (normalizedValue.isEmpty()) {
            throw new IllegalArgumentException(
                label + " cannot be blank"
            );
        }

        if (normalizedValue.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                label + " cannot exceed " + MAX_LENGTH + " characters"
            );
        }

        return normalizedValue;
    }
}
