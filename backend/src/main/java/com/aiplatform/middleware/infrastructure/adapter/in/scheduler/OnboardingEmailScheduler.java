package com.aiplatform.middleware.infrastructure.adapter.in.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

import com.aiplatform.middleware.application.port.in.onboarding.send.SendOnboardingEmailsResult;
import com.aiplatform.middleware.application.port.in.onboarding.send.SendOnboardingEmailsUseCase;

/**
 * Triggers the onboarding sequence once a day ({@code app.onboarding.cron},
 * 9:00 Europe/Paris by default). Every instance runs it: the journal's unique
 * key keeps an email from being queued twice. Switched off with
 * {@code app.onboarding.scheduler.enabled=false}.
 */
public class OnboardingEmailScheduler {

    private static final Logger log = LoggerFactory.getLogger(OnboardingEmailScheduler.class);

    private final SendOnboardingEmailsUseCase sendOnboardingEmails;

    public OnboardingEmailScheduler(SendOnboardingEmailsUseCase sendOnboardingEmails) {
        this.sendOnboardingEmails = sendOnboardingEmails;
    }

    @Scheduled(cron = "${app.onboarding.cron:0 0 9 * * *}", zone = "${app.onboarding.zone:Europe/Paris}")
    public void run() {
        SendOnboardingEmailsResult result = sendOnboardingEmails.execute();
        if (result.failed() > 0) {
            log.warn("Onboarding run: {} queued, {} skipped, {} failed (retried on the next run)",
                result.sent(), result.skipped(), result.failed());
        } else {
            log.info("Onboarding run: {} queued, {} skipped", result.sent(), result.skipped());
        }
    }
}
