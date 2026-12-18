package com.aiplatform.middleware.domain.onboarding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class OnboardingEmailTest {

    private static final Instant NOW = Instant.parse("2026-03-10T08:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(60);

    private static OnboardingEmail email() {
        return OnboardingEmail.create("Welcome", 1, OnboardingAudience.ALL, "Hi {{firstName}}", "<p>Hello</p>", NOW);
    }

    // ---------- Creation ----------

    @Test
    void shouldStartPausedWithTrimmedFields() {
        OnboardingEmail email = OnboardingEmail.create(
            "  Welcome  ", 0, OnboardingAudience.WITH_ORGANIZATION, " Hi ", " <p>Hello</p> ", NOW
        );

        assertThat(email.getStatus()).isEqualTo(OnboardingEmailStatus.PAUSED);
        assertThat(email.isActive()).isFalse();
        assertThat(email.getName()).isEqualTo("Welcome");
        assertThat(email.getSubject()).isEqualTo("Hi");
        assertThat(email.getBodyHtml()).isEqualTo("<p>Hello</p>");
        assertThat(email.getDelayDays()).isZero();
        assertThat(email.getCreatedAt()).isEqualTo(NOW);
        assertThat(email.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldRejectInvalidFields() {
        assertInvalid(" ", 1, OnboardingAudience.ALL, "Hi", "<p>x</p>", "Name must not be empty");
        assertInvalid("x".repeat(101), 1, OnboardingAudience.ALL, "Hi", "<p>x</p>", "Name must be at most 100");
        assertInvalid("Welcome", -1, OnboardingAudience.ALL, "Hi", "<p>x</p>", "Delay must be between 0 and 365");
        assertInvalid("Welcome", 366, OnboardingAudience.ALL, "Hi", "<p>x</p>", "Delay must be between 0 and 365");
        assertInvalid("Welcome", 1, null, "Hi", "<p>x</p>", "Audience is required");
        assertInvalid("Welcome", 1, OnboardingAudience.ALL, null, "<p>x</p>", "Subject must not be empty");
        assertInvalid("Welcome", 1, OnboardingAudience.ALL, "x".repeat(201), "<p>x</p>", "Subject must be at most 200");
        assertInvalid("Welcome", 1, OnboardingAudience.ALL, "Hi\r\nBcc: x@evil.com", "<p>x</p>", "one line");
        assertInvalid("Welcome", 1, OnboardingAudience.ALL, "Hi", "", "Body must not be empty");
        assertInvalid("Welcome", 1, OnboardingAudience.ALL, "Hi", "x".repeat(50_001), "Body must be at most 50000");
    }

    @Test
    void shouldRejectUnknownVariables() {
        assertInvalid("Welcome", 1, OnboardingAudience.ALL, "Hi {{lastName}}", "<p>x</p>", "Unknown variable(s) in subject: {{lastName}}");
        assertInvalid("Welcome", 1, OnboardingAudience.ALL, "Hi", "<p>{{ first name }}</p>", "Unknown variable(s) in body: {{first name}}");
    }

    @Test
    void shouldAcceptKnownVariablesWithSpaces() {
        OnboardingEmail email = OnboardingEmail.create(
            "Welcome", 1, OnboardingAudience.ALL, "Hi {{ firstName }}", "<a href=\"{{frontendUrl}}/x\">x</a>", NOW
        );

        assertThat(email.getSubject()).isEqualTo("Hi {{ firstName }}");
    }

    // ---------- Update ----------

    @Test
    void shouldUpdateFieldsAndTimestamp() {
        OnboardingEmail email = email();

        boolean changed = email.update("Renamed", 3, OnboardingAudience.WITHOUT_ORGANIZATION, "New", "<p>New</p>", LATER);

        assertThat(changed).isTrue();
        assertThat(email.getName()).isEqualTo("Renamed");
        assertThat(email.getDelayDays()).isEqualTo(3);
        assertThat(email.getAudience()).isEqualTo(OnboardingAudience.WITHOUT_ORGANIZATION);
        assertThat(email.getSubject()).isEqualTo("New");
        assertThat(email.getBodyHtml()).isEqualTo("<p>New</p>");
        assertThat(email.getUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void shouldReportNoChangeAndKeepTimestamp() {
        OnboardingEmail email = email();

        boolean changed = email.update(" Welcome ", 1, OnboardingAudience.ALL, "Hi {{firstName}}", "<p>Hello</p>", LATER);

        assertThat(changed).isFalse();
        assertThat(email.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldKeepPreviousFieldsWhenUpdateIsInvalid() {
        OnboardingEmail email = email();

        assertThatThrownBy(() -> email.update("Renamed", 999, OnboardingAudience.ALL, "Hi", "<p>x</p>", LATER))
            .isInstanceOf(InvalidOnboardingEmailException.class);
        assertThat(email.getName()).isEqualTo("Welcome");
        assertThat(email.getDelayDays()).isEqualTo(1);
    }

    // ---------- Status ----------

    @Test
    void shouldActivatePauseAndArchive() {
        OnboardingEmail email = email();

        assertThat(email.activate(LATER)).isTrue();
        assertThat(email.isActive()).isTrue();
        assertThat(email.getUpdatedAt()).isEqualTo(LATER);
        assertThat(email.activate(LATER.plusSeconds(1))).isFalse();
        assertThat(email.getUpdatedAt()).isEqualTo(LATER);

        assertThat(email.pause(LATER)).isTrue();
        assertThat(email.getStatus()).isEqualTo(OnboardingEmailStatus.PAUSED);
        assertThat(email.pause(LATER)).isFalse();

        assertThat(email.archive(LATER)).isTrue();
        assertThat(email.isArchived()).isTrue();
        assertThat(email.archive(LATER)).isFalse();
    }

    @Test
    void shouldFreezeAnArchivedEmail() {
        OnboardingEmail email = email();
        email.archive(LATER);

        assertThatThrownBy(() -> email.activate(LATER)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> email.pause(LATER)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> email.update("x", 1, OnboardingAudience.ALL, "x", "<p>x</p>", LATER))
            .isInstanceOf(IllegalStateException.class);
    }

    private static void assertInvalid(
        String name, int delay, OnboardingAudience audience, String subject, String body, String message
    ) {
        assertThatThrownBy(() -> OnboardingEmail.create(name, delay, audience, subject, body, NOW))
            .isInstanceOf(InvalidOnboardingEmailException.class)
            .hasMessageContaining(message);
    }
}
