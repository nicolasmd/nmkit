package com.aiplatform.middleware.domain.onboarding;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.onboarding.OnboardingSchedule.Window;

class OnboardingScheduleTest {

    private static final Instant NOW = Instant.parse("2026-03-10T08:00:00Z");

    private static OnboardingEmail email(int delayDays, OnboardingAudience audience, boolean active) {
        OnboardingEmail email = OnboardingEmail.create("Day " + delayDays, delayDays, audience, "Subject", "<p>Body</p>", NOW);
        if (active) {
            email.activate(NOW);
        }
        return email;
    }

    @Test
    void shouldMakeEachEmailDueUntilTheNextDelay() {
        OnboardingEmail day7 = email(7, OnboardingAudience.ALL, true);
        OnboardingEmail day1 = email(1, OnboardingAudience.ALL, true);
        OnboardingEmail day3 = email(3, OnboardingAudience.ALL, true);

        List<Window> windows = OnboardingSchedule.of(List.of(day7, day1, day3));

        assertThat(windows).containsExactly(
            new Window(day1.getId(), 1, 2),
            new Window(day3.getId(), 3, 6),
            new Window(day7.getId(), 7, 7 + OnboardingSchedule.LAST_STEP_CATCH_UP_DAYS - 1)
        );
    }

    @Test
    void shouldGiveVariantsOfTheSameDelayTheSameWindow() {
        OnboardingEmail withoutOrganization = email(1, OnboardingAudience.WITHOUT_ORGANIZATION, true);
        OnboardingEmail withOrganization = email(1, OnboardingAudience.WITH_ORGANIZATION, true);
        OnboardingEmail day3 = email(3, OnboardingAudience.ALL, true);

        List<Window> windows = OnboardingSchedule.of(List.of(withoutOrganization, withOrganization, day3));

        assertThat(windows).contains(
            new Window(withoutOrganization.getId(), 1, 2),
            new Window(withOrganization.getId(), 1, 2)
        );
    }

    @Test
    void shouldIgnoreEmailsThatAreNotActive() {
        OnboardingEmail day1 = email(1, OnboardingAudience.ALL, true);
        OnboardingEmail pausedDay2 = email(2, OnboardingAudience.ALL, false);
        OnboardingEmail archivedDay3 = email(3, OnboardingAudience.ALL, false);
        archivedDay3.archive(NOW);

        // The paused email does not shorten the window of day 1
        assertThat(OnboardingSchedule.of(List.of(day1, pausedDay2, archivedDay3)))
            .containsExactly(new Window(day1.getId(), 1, OnboardingSchedule.LAST_STEP_CATCH_UP_DAYS));
    }

    @Test
    void shouldReturnNothingWithoutActiveEmail() {
        assertThat(OnboardingSchedule.of(List.of())).isEmpty();
    }
}
