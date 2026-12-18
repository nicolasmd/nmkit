package com.aiplatform.middleware.domain.onboarding;

import java.time.Instant;
import java.util.Objects;

/**
 * One email of the onboarding sequence, written by a platform administrator:
 * sent {@link #getDelayDays() delayDays} calendar days after the account was
 * created, to the users of its {@link #getAudience() audience}.
 *
 * <p>The body is HTML already cleaned by the application (whitelist); it may
 * hold the variables of {@link OnboardingPlaceholders}. A new email starts
 * {@link OnboardingEmailStatus#PAUSED paused}, so it can be tested before it
 * reaches anyone. An archived email can no longer change.
 */
public final class OnboardingEmail {

    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_SUBJECT_LENGTH = 200;
    public static final int MAX_BODY_LENGTH = 50_000;
    public static final int MAX_DELAY_DAYS = 365;

    private final OnboardingEmailId id;
    private String name;
    private int delayDays;
    private OnboardingAudience audience;
    private String subject;
    private String bodyHtml;
    private OnboardingEmailStatus status;
    private final Instant createdAt;
    private Instant updatedAt;

    private OnboardingEmail(
        OnboardingEmailId id,
        String name,
        int delayDays,
        OnboardingAudience audience,
        String subject,
        String bodyHtml,
        OnboardingEmailStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
        apply(name, delayDays, audience, subject, bodyHtml);
    }

    public static OnboardingEmail create(
        String name,
        int delayDays,
        OnboardingAudience audience,
        String subject,
        String bodyHtml,
        Instant now
    ) {
        return new OnboardingEmail(
            OnboardingEmailId.generate(),
            name, delayDays, audience, subject, bodyHtml,
            OnboardingEmailStatus.PAUSED,
            now, now
        );
    }

    public static OnboardingEmail reconstitute(
        OnboardingEmailId id,
        String name,
        int delayDays,
        OnboardingAudience audience,
        String subject,
        String bodyHtml,
        OnboardingEmailStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        return new OnboardingEmail(id, name, delayDays, audience, subject, bodyHtml, status, createdAt, updatedAt);
    }

    /**
     * Replaces the editable fields. Users who already received the email do
     * not get it again.
     *
     * @return {@code false} if nothing changed
     * @throws IllegalStateException if the email is archived
     */
    public boolean update(
        String name,
        int delayDays,
        OnboardingAudience audience,
        String subject,
        String bodyHtml,
        Instant now
    ) {
        requireNotArchived();
        String previousName = this.name;
        int previousDelay = this.delayDays;
        OnboardingAudience previousAudience = this.audience;
        String previousSubject = this.subject;
        String previousBody = this.bodyHtml;

        apply(name, delayDays, audience, subject, bodyHtml);

        boolean unchanged = this.name.equals(previousName)
            && this.delayDays == previousDelay
            && this.audience == previousAudience
            && this.subject.equals(previousSubject)
            && this.bodyHtml.equals(previousBody);
        if (unchanged) {
            return false;
        }
        this.updatedAt = Objects.requireNonNull(now);
        return true;
    }

    /** @return {@code false} if already active */
    public boolean activate(Instant now) {
        return changeStatus(OnboardingEmailStatus.ACTIVE, now);
    }

    /** @return {@code false} if already paused */
    public boolean pause(Instant now) {
        return changeStatus(OnboardingEmailStatus.PAUSED, now);
    }

    /** @return {@code false} if already archived */
    public boolean archive(Instant now) {
        if (isArchived()) {
            return false;
        }
        return changeStatus(OnboardingEmailStatus.ARCHIVED, now);
    }

    public boolean isActive() {
        return status == OnboardingEmailStatus.ACTIVE;
    }

    public boolean isArchived() {
        return status == OnboardingEmailStatus.ARCHIVED;
    }

    private boolean changeStatus(OnboardingEmailStatus target, Instant now) {
        Objects.requireNonNull(now);
        if (status == target) {
            return false;
        }
        requireNotArchived();
        this.status = target;
        this.updatedAt = now;
        return true;
    }

    private void requireNotArchived() {
        if (isArchived()) {
            throw new IllegalStateException("Onboarding email archived: " + id.value());
        }
    }

    private void apply(String name, int delayDays, OnboardingAudience audience, String subject, String bodyHtml) {
        String cleanName = requireText(name, "Name", MAX_NAME_LENGTH);
        String cleanSubject = requireText(subject, "Subject", MAX_SUBJECT_LENGTH);
        if (cleanSubject.indexOf('\n') >= 0 || cleanSubject.indexOf('\r') >= 0) {
            throw new InvalidOnboardingEmailException("Subject must fit on one line");
        }
        String cleanBody = requireText(bodyHtml, "Body", MAX_BODY_LENGTH);
        if (delayDays < 0 || delayDays > MAX_DELAY_DAYS) {
            throw new InvalidOnboardingEmailException("Delay must be between 0 and " + MAX_DELAY_DAYS + " days");
        }
        if (audience == null) {
            throw new InvalidOnboardingEmailException("Audience is required");
        }
        OnboardingPlaceholders.requireKnown(cleanSubject, "subject");
        OnboardingPlaceholders.requireKnown(cleanBody, "body");

        this.name = cleanName;
        this.delayDays = delayDays;
        this.audience = audience;
        this.subject = cleanSubject;
        this.bodyHtml = cleanBody;
    }

    private static String requireText(String value, String field, int maxLength) {
        String clean = value == null ? "" : value.strip();
        if (clean.isEmpty()) {
            throw new InvalidOnboardingEmailException(field + " must not be empty");
        }
        if (clean.length() > maxLength) {
            throw new InvalidOnboardingEmailException(field + " must be at most " + maxLength + " characters");
        }
        return clean;
    }

    public OnboardingEmailId getId() { return id; }
    public String getName() { return name; }
    public int getDelayDays() { return delayDays; }
    public OnboardingAudience getAudience() { return audience; }
    public String getSubject() { return subject; }
    public String getBodyHtml() { return bodyHtml; }
    public OnboardingEmailStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
