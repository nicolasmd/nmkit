package com.aiplatform.middleware.application.service.onboarding;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailResult;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailOutcome;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.onboarding.OnboardingAudience;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.user.User;

/**
 * One onboarding email for one user. Must run in a transaction: the journal
 * entry and the outbox row are committed together, and the journal's unique
 * key makes a concurrent run (another instance) do nothing.
 *
 * <p>A user outside the email's audience is recorded as skipped: the email
 * is not reconsidered for them later, even if their situation changes.
 */
public class SendOnboardingEmailService implements SendOnboardingEmailUseCase {

    private final UserRepository userRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final OnboardingEmailRepository onboardingEmailRepository;
    private final OnboardingRepository onboardingRepository;
    private final OnboardingEmailMessages messages;
    private final EmailOutbox emailOutbox;
    private final Clock clock;

    public SendOnboardingEmailService(
        UserRepository userRepository,
        OrganizationMembershipRepository membershipRepository,
        OnboardingEmailRepository onboardingEmailRepository,
        OnboardingRepository onboardingRepository,
        OnboardingEmailMessages messages,
        EmailOutbox emailOutbox,
        Clock clock
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.onboardingEmailRepository = Objects.requireNonNull(onboardingEmailRepository);
        this.onboardingRepository = Objects.requireNonNull(onboardingRepository);
        this.messages = Objects.requireNonNull(messages);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public SendOnboardingEmailResult execute(SendOnboardingEmailCommand command) {
        Instant now = clock.instant();

        // Re-checked on fresh data: the email or the user may have changed since the batch query
        OnboardingEmail email = onboardingEmailRepository.findById(command.emailId())
            .filter(OnboardingEmail::isActive)
            .orElse(null);
        User user = userRepository.findById(command.userId()).orElse(null);
        if (email == null || user == null || !user.isActive() || !user.isEmailVerified() || !user.acceptsMarketingEmails()) {
            return SendOnboardingEmailResult.NOT_ELIGIBLE;
        }

        OnboardingEmailOutcome outcome = inAudience(user, email.getAudience())
            ? OnboardingEmailOutcome.SENT
            : OnboardingEmailOutcome.SKIPPED;

        if (!onboardingRepository.recordIfAbsent(user.getId(), email.getId(), outcome, now)) {
            return SendOnboardingEmailResult.ALREADY_HANDLED;
        }

        if (outcome == OnboardingEmailOutcome.SKIPPED) {
            return SendOnboardingEmailResult.SKIPPED;
        }

        emailOutbox.enqueue(messages.to(user, email));
        return SendOnboardingEmailResult.SENT;
    }

    private boolean inAudience(User user, OnboardingAudience audience) {
        List<OrganizationMembership> memberships = membershipRepository.findByUserId(user.getId())
            .stream()
            .filter(OrganizationMembership::isActive)
            .toList();

        boolean hasOrganization = !memberships.isEmpty();
        // One count per organization: only when the audience needs it
        boolean hasTeam = audience.needsTeamInformation() && memberships.stream()
            .anyMatch(m -> membershipRepository.countActiveMembers(m.getOrganizationId()) >= 2);

        return audience.matches(hasOrganization, hasTeam);
    }
}
