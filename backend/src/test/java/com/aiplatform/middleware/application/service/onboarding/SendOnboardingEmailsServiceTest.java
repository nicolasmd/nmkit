package com.aiplatform.middleware.application.service.onboarding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.aiplatform.middleware.application.port.in.onboarding.send.SendOnboardingEmailsResult;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailResult;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingRepository;
import com.aiplatform.middleware.domain.onboarding.OnboardingAudience;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SendOnboardingEmailsServiceTest {

    /** 9:00 in Paris (UTC+1 in March before DST): today is 2026-03-10. */
    private static final Instant NOW = Instant.parse("2026-03-10T08:00:00Z");
    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    @Mock
    private OnboardingEmailRepository onboardingEmailRepository;

    @Mock
    private OnboardingRepository onboardingRepository;

    @Mock
    private SendOnboardingEmailUseCase sendOne;

    private SendOnboardingEmailsService service;

    private final OnboardingEmail day1 = active(1);
    private final OnboardingEmail day3 = active(3);
    private final OnboardingEmail day7 = active(7);

    @BeforeEach
    void setUp() {
        service = new SendOnboardingEmailsService(
            onboardingEmailRepository, onboardingRepository, sendOne, Clock.fixed(NOW, ZoneOffset.UTC), PARIS, 2
        );
        when(onboardingEmailRepository.findActive()).thenReturn(List.of(day1, day3, day7));
        when(onboardingRepository.findDueUserIds(any(), any(), any(), any(), anyInt())).thenReturn(List.of());
    }

    private static OnboardingEmail active(int delayDays) {
        OnboardingEmail email = OnboardingEmail.create(
            "Day " + delayDays, delayDays, OnboardingAudience.ALL, "Subject", "<p>Body</p>", NOW
        );
        email.activate(NOW);
        return email;
    }

    @Test
    void shouldSelectEachEmailOnCalendarDaysInTheConfiguredZone() {
        service.execute();

        // Day 1: created on Mar 8 or Mar 9 (due on day 1, caught up until day 3 is due)
        verify(onboardingRepository).findDueUserIds(
            eq(day1.getId()),
            eq(Instant.parse("2026-03-07T23:00:00Z")),
            eq(Instant.parse("2026-03-09T23:00:00Z")),
            eq(Optional.empty()), eq(2));
        // Day 3: created Mar 4 to Mar 7
        verify(onboardingRepository).findDueUserIds(
            eq(day3.getId()),
            eq(Instant.parse("2026-03-03T23:00:00Z")),
            eq(Instant.parse("2026-03-07T23:00:00Z")),
            eq(Optional.empty()), eq(2));
        // Day 7: created Feb 25 to Mar 3 (7 catch-up days for the last delay)
        verify(onboardingRepository).findDueUserIds(
            eq(day7.getId()),
            eq(Instant.parse("2026-02-24T23:00:00Z")),
            eq(Instant.parse("2026-03-03T23:00:00Z")),
            eq(Optional.empty()), eq(2));
    }

    @Test
    void shouldIncludeTodaysAccountsForAnEmailDueOnTheDayOfSignup() {
        OnboardingEmail day0 = active(0);
        when(onboardingEmailRepository.findActive()).thenReturn(List.of(day0));

        service.execute();

        // Created Mar 4 to today (7 catch-up days): up to the start of tomorrow
        verify(onboardingRepository).findDueUserIds(
            eq(day0.getId()),
            eq(Instant.parse("2026-03-03T23:00:00Z")),
            eq(Instant.parse("2026-03-10T23:00:00Z")),
            eq(Optional.empty()), eq(2));
    }

    @Test
    void shouldDoNothingWithoutActiveEmail() {
        when(onboardingEmailRepository.findActive()).thenReturn(List.of());

        SendOnboardingEmailsResult result = service.execute();

        assertThat(result).isEqualTo(new SendOnboardingEmailsResult(0, 0, 0));
        verify(onboardingRepository, never()).findDueUserIds(any(), any(), any(), any(), anyInt());
    }

    @Test
    void shouldPageThroughDueUsersAndCountOutcomes() {
        UserId a = UserId.generate();
        UserId b = UserId.generate();
        UserId c = UserId.generate();
        when(onboardingRepository.findDueUserIds(eq(day1.getId()), any(), any(), eq(Optional.empty()), anyInt()))
            .thenReturn(List.of(a, b));
        when(onboardingRepository.findDueUserIds(eq(day1.getId()), any(), any(), eq(Optional.of(b)), anyInt()))
            .thenReturn(List.of(c));
        when(sendOne.execute(new SendOnboardingEmailCommand(a, day1.getId()))).thenReturn(SendOnboardingEmailResult.SENT);
        when(sendOne.execute(new SendOnboardingEmailCommand(b, day1.getId()))).thenReturn(SendOnboardingEmailResult.ALREADY_HANDLED);
        when(sendOne.execute(new SendOnboardingEmailCommand(c, day1.getId()))).thenReturn(SendOnboardingEmailResult.SENT);

        SendOnboardingEmailsResult result = service.execute();

        assertThat(result).isEqualTo(new SendOnboardingEmailsResult(2, 0, 0));
    }

    @Test
    void shouldContinueWhenOneUserFails() {
        UserId failing = UserId.generate();
        UserId skipped = UserId.generate();
        when(onboardingRepository.findDueUserIds(eq(day3.getId()), any(), any(), eq(Optional.empty()), anyInt()))
            .thenReturn(List.of(failing, skipped));
        when(sendOne.execute(new SendOnboardingEmailCommand(failing, day3.getId())))
            .thenThrow(new IllegalStateException("boom"));
        when(sendOne.execute(new SendOnboardingEmailCommand(skipped, day3.getId())))
            .thenReturn(SendOnboardingEmailResult.SKIPPED);

        SendOnboardingEmailsResult result = service.execute();

        assertThat(result).isEqualTo(new SendOnboardingEmailsResult(0, 1, 1));
    }
}
