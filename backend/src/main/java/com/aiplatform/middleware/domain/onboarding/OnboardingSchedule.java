package com.aiplatform.middleware.domain.onboarding;

import java.util.Collection;
import java.util.List;

/**
 * When each active onboarding email is due, in calendar days after the
 * account creation.
 *
 * <p>An email is due from its delay until the next distinct delay of the
 * sequence (excluded): a missed daily run is caught up the next day, but a
 * user never gets an outdated email (someone already at day 3 does not
 * receive the day-1 one). The emails of the last delay stay due for
 * {@value #LAST_STEP_CATCH_UP_DAYS} days.
 *
 * <p>Several emails may share a delay (variants for different audiences):
 * they share the same window.
 */
public final class OnboardingSchedule {

    public static final int LAST_STEP_CATCH_UP_DAYS = 7;

    /**
     * @param emailId  the email
     * @param firstDay first day it is due (its delay)
     * @param lastDay  last day it is still due, included
     */
    public record Window(OnboardingEmailId emailId, int firstDay, int lastDay) {
    }

    private OnboardingSchedule() {
    }

    /** Windows of the active emails among {@code emails}, by increasing delay. */
    public static List<Window> of(Collection<OnboardingEmail> emails) {
        List<OnboardingEmail> active = emails.stream()
            .filter(OnboardingEmail::isActive)
            .sorted((a, b) -> Integer.compare(a.getDelayDays(), b.getDelayDays()))
            .toList();
        List<Integer> delays = active.stream()
            .map(OnboardingEmail::getDelayDays)
            .distinct()
            .toList();

        return active.stream()
            .map(email -> {
                int delay = email.getDelayDays();
                int index = delays.indexOf(delay);
                int lastDay = index + 1 < delays.size()
                    ? delays.get(index + 1) - 1
                    : delay + LAST_STEP_CATCH_UP_DAYS - 1;
                return new Window(email.getId(), delay, lastDay);
            })
            .toList();
    }
}
