package com.aiplatform.middleware.application.service.onboarding;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.application.port.in.onboarding.send.SendOnboardingEmailsResult;
import com.aiplatform.middleware.application.port.in.onboarding.send.SendOnboardingEmailsUseCase;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailResult;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingRepository;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.onboarding.OnboardingSchedule;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Finds the users due for each active onboarding email and hands each one to
 * {@link SendOnboardingEmailUseCase} (one transaction per user, so one
 * failure does not cancel the others).
 *
 * <p>Days are calendar days in the configured time zone: an account created
 * on Monday at 23:00 gets the day-1 email on Tuesday's run.
 *
 * <p>The sequence is read from the database on each run: emails activated,
 * paused or edited by an administrator are taken into account the next day.
 * Due windows and catch-up: see {@link OnboardingSchedule}.
 *
 * <p>The delay counts from the account creation, not from the email
 * verification: a user who verifies late joins the sequence where it is.
 */
public class SendOnboardingEmailsService implements SendOnboardingEmailsUseCase {

    private final OnboardingEmailRepository onboardingEmailRepository;
    private final OnboardingRepository onboardingRepository;
    private final SendOnboardingEmailUseCase sendOnboardingEmail;
    private final Clock clock;
    private final ZoneId zone;
    private final int pageSize;

    public SendOnboardingEmailsService(
        OnboardingEmailRepository onboardingEmailRepository,
        OnboardingRepository onboardingRepository,
        SendOnboardingEmailUseCase sendOnboardingEmail,
        Clock clock,
        ZoneId zone,
        int pageSize
    ) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be positive");
        }
        this.onboardingEmailRepository = Objects.requireNonNull(onboardingEmailRepository);
        this.onboardingRepository = Objects.requireNonNull(onboardingRepository);
        this.sendOnboardingEmail = Objects.requireNonNull(sendOnboardingEmail);
        this.clock = Objects.requireNonNull(clock);
        this.zone = Objects.requireNonNull(zone);
        this.pageSize = pageSize;
    }

    @Override
    public SendOnboardingEmailsResult execute() {
        LocalDate today = LocalDate.ofInstant(clock.instant(), zone);
        Counters counters = new Counters();

        for (OnboardingSchedule.Window window : OnboardingSchedule.of(onboardingEmailRepository.findActive())) {
            processEmail(window, today, counters);
        }

        return new SendOnboardingEmailsResult(counters.sent, counters.skipped, counters.failed);
    }

    private void processEmail(OnboardingSchedule.Window window, LocalDate today, Counters counters) {
        OnboardingEmailId emailId = window.emailId();

        // Accounts created between (today - lastDay) and (today - firstDay), both days included
        Instant createdFrom = startOfDay(today.minusDays(window.lastDay()));
        Instant createdBefore = startOfDay(today.minusDays(window.firstDay() - 1L));

        Optional<UserId> after = Optional.empty();
        List<UserId> page;
        do {
            page = onboardingRepository.findDueUserIds(emailId, createdFrom, createdBefore, after, pageSize);
            for (UserId userId : page) {
                handle(userId, emailId, counters);
            }
            after = page.isEmpty() ? after : Optional.of(page.getLast());
        } while (page.size() == pageSize);
    }

    private void handle(UserId userId, OnboardingEmailId emailId, Counters counters) {
        try {
            SendOnboardingEmailResult result = sendOnboardingEmail.execute(
                new SendOnboardingEmailCommand(userId, emailId)
            );
            switch (result) {
                case SENT -> counters.sent++;
                case SKIPPED -> counters.skipped++;
                case NOT_ELIGIBLE, ALREADY_HANDLED -> { }
            }
        } catch (RuntimeException e) {
            // Nothing was recorded (rolled back): the user is retried on the next run
            counters.failed++;
        }
    }

    private Instant startOfDay(LocalDate day) {
        return day.atStartOfDay(zone).toInstant();
    }

    private static final class Counters {
        private int sent;
        private int skipped;
        private int failed;
    }
}
