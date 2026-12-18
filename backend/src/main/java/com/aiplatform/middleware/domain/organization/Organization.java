package com.aiplatform.middleware.domain.organization;

import java.time.Instant;
import java.util.Objects;


public final class Organization {

    private final OrganizationId id;
    private String name;
    private OrganizationStatus status;
    private final Instant createdAt;
    private Instant updatedAt;

    private Organization(
        OrganizationId id,
        String name,
        OrganizationStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = id;
        this.name = validateName(name);
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static Organization create(
        String name,
        Instant now
    ) {
        return new Organization(
            OrganizationId.generate(),
            name,
            OrganizationStatus.INACTIVE,
            now,
            now
        );
    }

    public static Organization reconstitute(
        OrganizationId id,
        String name,
        OrganizationStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        return new Organization(
            id,
            name,
            status,
            createdAt,
            updatedAt
        );
    }

    /**
     * Deactivates the organization.
     *
     * @return {@code true} if the status changed, {@code false} if the
     *         organization was already inactive (nothing is modified)
     */
    public boolean deactivate(Instant now) {
        Objects.requireNonNull(now);
        requireNotSuspended();

        if (this.status == OrganizationStatus.INACTIVE) {
            return false;
        }

        this.status = OrganizationStatus.INACTIVE;
        this.updatedAt = now;
        return true;
    }

    /**
     * Activates the organization (organizations are created inactive).
     *
     * @return {@code true} if the status changed, {@code false} if the
     *         organization was already active (nothing is modified)
     */
    public boolean activate(Instant now) {
        Objects.requireNonNull(now);
        requireNotSuspended();

        if (this.status == OrganizationStatus.ACTIVE) {
            return false;
        }

        this.status = OrganizationStatus.ACTIVE;
        this.updatedAt = now;
        return true;
    }

    /**
     * Suspends the organization (platform administration). Whatever its
     * previous status, it becomes {@link OrganizationStatus#SUSPENDED}.
     *
     * @return {@code false} if it was already suspended (nothing changed)
     */
    public boolean suspend(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == OrganizationStatus.SUSPENDED) {
            return false;
        }

        this.status = OrganizationStatus.SUSPENDED;
        this.updatedAt = now;
        return true;
    }

    /**
     * Lifts a suspension (platform administration): the organization goes
     * back to {@link OrganizationStatus#ACTIVE}.
     *
     * @return {@code false} if it was not suspended (nothing changed)
     */
    public boolean unsuspend(Instant now) {
        Objects.requireNonNull(now);

        if (this.status != OrganizationStatus.SUSPENDED) {
            return false;
        }

        this.status = OrganizationStatus.ACTIVE;
        this.updatedAt = now;
        return true;
    }

    public boolean isSuspended() {
        return this.status == OrganizationStatus.SUSPENDED;
    }

    /**
     * Activation and deactivation belong to the organization's administrators;
     * they must never lift a suspension decided by the platform.
     */
    private void requireNotSuspended() {
        if (this.status == OrganizationStatus.SUSPENDED) {
            throw new IllegalStateException("Organization is suspended");
        }
    }

    public OrganizationId getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public boolean isActive() {
        return this.status == OrganizationStatus.ACTIVE;
    }

    /**
     * Renames the organization.
     *
     * @return {@code true} if the name changed, {@code false} if the new name
     *         is identical to the current one (nothing is modified)
     */
    public boolean rename(String name, Instant now) {
        Objects.requireNonNull(now);

        String validatedName = validateName(name);

        if (this.name.equals(validatedName)) {
            return false;
        }

        this.name = validatedName;
        this.updatedAt = now;
        return true;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    public OrganizationStatus getStatus() {
        return this.status;
    }

    private static String validateName(String name) {
        Objects.requireNonNull(
            name,
            "Organization name is required"
        );

        String normalizedName = name.trim();

        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException(
                "Organization name cannot be blank"
            );
        }

        return normalizedName;
    }

}
