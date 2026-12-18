package com.aiplatform.middleware.application.service.onboarding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailResult;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailOutcome;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingRepository;
import com.aiplatform.middleware.application.port.out.user.UnsubscribeTokenSigner;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.onboarding.OnboardingAudience;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SendOnboardingEmailServiceTest {

    private static final Instant NOW = Instant.parse("2026-03-10T08:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrganizationMembershipRepository membershipRepository;

    @Mock
    private OnboardingEmailRepository onboardingEmailRepository;

    @Mock
    private OnboardingRepository onboardingRepository;

    @Mock
    private EmailOutbox emailOutbox;

    @Mock
    private UnsubscribeTokenSigner signer;

    private SendOnboardingEmailService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new SendOnboardingEmailService(
            userRepository, membershipRepository, onboardingEmailRepository, onboardingRepository,
            new OnboardingEmailMessages(signer), emailOutbox, Clock.fixed(NOW, ZoneOffset.UTC)
        );
        user = User.create(new Email("john@acme.com"), "John", "Doe", NOW.minusSeconds(2 * 86_400));
        user.verifyEmail(NOW.minusSeconds(86_400));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(membershipRepository.findByUserId(user.getId())).thenReturn(List.of());
        when(signer.sign(user.getId())).thenReturn("signed-token");
        when(onboardingRepository.recordIfAbsent(any(), any(), any(), any())).thenReturn(true);
    }

    private OnboardingEmail activeEmail(OnboardingAudience audience) {
        OnboardingEmail email = OnboardingEmail.create(
            "Welcome", 1, audience, "Welcome {{firstName}}", "<p>Hello {{firstName}}</p>", NOW.minusSeconds(3600)
        );
        email.activate(NOW.minusSeconds(3600));
        when(onboardingEmailRepository.findById(email.getId())).thenReturn(Optional.of(email));
        return email;
    }

    private SendOnboardingEmailResult execute(OnboardingEmail email) {
        return service.execute(new SendOnboardingEmailCommand(user.getId(), email.getId()));
    }

    private EmailMessage enqueued() {
        ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(captor.capture());
        return captor.getValue();
    }

    private void memberOf(long activeMembers) {
        OrganizationId organizationId = OrganizationId.generate();
        when(membershipRepository.countActiveMembers(organizationId)).thenReturn(activeMembers);
        OrganizationMembership membership =
            OrganizationMembership.create(organizationId, user.getId(), OrganizationRole.ADMIN, NOW);
        when(membershipRepository.findByUserId(user.getId())).thenReturn(List.of(membership));
    }

    // ---------- Sent ----------

    @Test
    void shouldRecordAndEnqueueTheEmailContentForTheUser() {
        OnboardingEmail email = activeEmail(OnboardingAudience.ALL);

        SendOnboardingEmailResult result = execute(email);

        assertThat(result).isEqualTo(SendOnboardingEmailResult.SENT);
        verify(onboardingRepository).recordIfAbsent(user.getId(), email.getId(), OnboardingEmailOutcome.SENT, NOW);

        EmailMessage message = enqueued();
        assertThat(message.to()).isEqualTo(user.getEmail());
        assertThat(message.template()).isEqualTo(EmailTemplate.ONBOARDING);
        // Variables are filled in by the renderer, not here
        assertThat(message.params())
            .containsEntry("firstName", "John")
            .containsEntry("subject", "Welcome {{firstName}}")
            .containsEntry("bodyHtml", "<p>Hello {{firstName}}</p>")
            .containsEntry(EmailTemplate.UNSUBSCRIBE_TOKEN_PARAM, "signed-token");
    }

    @Test
    void shouldSendToUserWithoutOrganizationWhenTargeted() {
        assertThat(execute(activeEmail(OnboardingAudience.WITHOUT_ORGANIZATION)))
            .isEqualTo(SendOnboardingEmailResult.SENT);
    }

    @Test
    void shouldSendToUserAloneInTheOrganizationWhenTargeted() {
        memberOf(1);

        assertThat(execute(activeEmail(OnboardingAudience.ORGANIZATION_WITHOUT_TEAM)))
            .isEqualTo(SendOnboardingEmailResult.SENT);
    }

    @Test
    void shouldIgnoreSuspendedMemberships() {
        OrganizationId organizationId = OrganizationId.generate();
        OrganizationMembership suspended =
            OrganizationMembership.create(organizationId, user.getId(), OrganizationRole.ADMIN, NOW);
        suspended.suspend(NOW);
        when(membershipRepository.findByUserId(user.getId())).thenReturn(List.of(suspended));

        assertThat(execute(activeEmail(OnboardingAudience.WITHOUT_ORGANIZATION)))
            .isEqualTo(SendOnboardingEmailResult.SENT);
    }

    // ---------- Skipped ----------

    @Test
    void shouldSkipUserOutsideTheAudience() {
        memberOf(1);
        OnboardingEmail email = activeEmail(OnboardingAudience.WITHOUT_ORGANIZATION);

        SendOnboardingEmailResult result = execute(email);

        assertThat(result).isEqualTo(SendOnboardingEmailResult.SKIPPED);
        verify(onboardingRepository).recordIfAbsent(user.getId(), email.getId(), OnboardingEmailOutcome.SKIPPED, NOW);
        verify(emailOutbox, never()).enqueue(any());
    }

    @Test
    void shouldSkipWhenTheTeamIsAlreadyThere() {
        memberOf(2);

        assertThat(execute(activeEmail(OnboardingAudience.ORGANIZATION_WITHOUT_TEAM)))
            .isEqualTo(SendOnboardingEmailResult.SKIPPED);
        verify(emailOutbox, never()).enqueue(any());
    }

    @Test
    void shouldNotCountMembersWhenTheAudienceDoesNotNeedIt() {
        memberOf(2);

        execute(activeEmail(OnboardingAudience.WITH_ORGANIZATION));

        verify(membershipRepository, never()).countActiveMembers(any());
    }

    // ---------- Nothing done ----------

    @Test
    void shouldNotSendTwice() {
        when(onboardingRepository.recordIfAbsent(any(), any(), any(), any())).thenReturn(false);

        SendOnboardingEmailResult result = execute(activeEmail(OnboardingAudience.ALL));

        assertThat(result).isEqualTo(SendOnboardingEmailResult.ALREADY_HANDLED);
        verify(emailOutbox, never()).enqueue(any());
    }

    @Test
    void shouldIgnoreEmailPausedSinceTheBatchQuery() {
        OnboardingEmail email = activeEmail(OnboardingAudience.ALL);
        email.pause(NOW);

        assertNotEligible(email);
    }

    @Test
    void shouldIgnoreUnsubscribedUser() {
        user.unsubscribeFromMarketingEmails(NOW);

        assertNotEligible(activeEmail(OnboardingAudience.ALL));
    }

    @Test
    void shouldIgnoreInactiveUser() {
        user.deactivate(NOW);

        assertNotEligible(activeEmail(OnboardingAudience.ALL));
    }

    @Test
    void shouldIgnoreUserWithUnverifiedEmail() {
        user = User.create(new Email("jane@acme.com"), "Jane", "Doe", NOW.minusSeconds(2 * 86_400));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertNotEligible(activeEmail(OnboardingAudience.ALL));
    }

    @Test
    void shouldIgnoreDeletedUser() {
        UserId deleted = UserId.generate();
        when(userRepository.findById(deleted)).thenReturn(Optional.empty());

        SendOnboardingEmailResult result = service.execute(
            new SendOnboardingEmailCommand(deleted, activeEmail(OnboardingAudience.ALL).getId()));

        assertThat(result).isEqualTo(SendOnboardingEmailResult.NOT_ELIGIBLE);
        verify(onboardingRepository, never()).recordIfAbsent(any(), any(), any(), any());
    }

    private void assertNotEligible(OnboardingEmail email) {
        SendOnboardingEmailResult result = execute(email);

        assertThat(result).isEqualTo(SendOnboardingEmailResult.NOT_ELIGIBLE);
        verify(onboardingRepository, never()).recordIfAbsent(any(), any(), any(), any());
        verify(emailOutbox, never()).enqueue(any());
    }
}
