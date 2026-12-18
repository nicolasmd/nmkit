package com.aiplatform.middleware.application.service.invitation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.organization.OrganizationAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMembershipAlreadyExistsException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.user.EmailNotVerifiedException;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.invitation.InvitationStatus;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.support.TestUsers;

@ExtendWith(MockitoExtension.class)
class CreateOrganizationInvitationServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Duration VALIDITY = Duration.ofDays(7);
    private static final Email INVITED = new Email("jane@acme.com");

    @Mock private OrganizationMembershipRepository membershipRepository;
    @Mock private OrganizationRepository organizationRepository;
    @Mock private OrganizationInvitationRepository invitationRepository;
    @Mock private UserRepository userRepository;
    @Mock private SecureTokenGenerator tokenGenerator;
    @Mock private EmailOutbox emailOutbox;
    @Mock private EmailVerificationPolicy emailVerificationPolicy;

    private CreateOrganizationInvitationService service;
    private Organization organization;
    private OrganizationId organizationId;
    private User admin;
    private CreateOrganizationInvitationCommand command;

    @BeforeEach
    void setUp() {
        organization = Organization.create("Acme", NOW);
        organizationId = organization.getId();
        admin = TestUsers.user("admin@acme.com");
        command = new CreateOrganizationInvitationCommand(organizationId, admin.getId(), " Jane@Acme.com ", OrganizationRole.ADMIN);

        service = new CreateOrganizationInvitationService(
            new OrganizationAccessPolicy(membershipRepository, organizationRepository),
            emailVerificationPolicy, organizationRepository, membershipRepository,
            invitationRepository, userRepository, tokenGenerator, emailOutbox,
            Clock.fixed(NOW, ZoneOffset.UTC), VALIDITY);
    }

    private void givenRequester(OrganizationRole role) {
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, admin.getId()))
            .thenReturn(Optional.of(OrganizationMembership.create(organizationId, admin.getId(), role, NOW)));
        if (role == OrganizationRole.ADMIN) {
            when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        }
    }

    private void givenInvitationCanBeSent() {
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(tokenGenerator.generate()).thenReturn("raw-token");
    }

    @Test
    void shouldCreateInvitationAndQueueEmailWithRawToken() {
        givenRequester(OrganizationRole.ADMIN);
        when(userRepository.findByEmail(INVITED)).thenReturn(Optional.empty());
        when(invitationRepository.findPendingByOrganizationIdAndEmail(organizationId, INVITED)).thenReturn(Optional.empty());
        givenInvitationCanBeSent();

        OrganizationInvitationView result = service.execute(command);

        ArgumentCaptor<OrganizationInvitation> saved = ArgumentCaptor.forClass(OrganizationInvitation.class);
        verify(invitationRepository).save(saved.capture());
        OrganizationInvitation invitation = saved.getValue();
        assertThat(invitation.getEmail()).isEqualTo(INVITED);
        assertThat(invitation.getRole()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(invitation.getTokenHash()).isEqualTo(SecretTokens.hashOf("raw-token"));
        assertThat(invitation.getExpiresAt()).isEqualTo(NOW.plus(VALIDITY));

        ArgumentCaptor<EmailMessage> email = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(email.capture());
        assertThat(email.getValue().to()).isEqualTo(INVITED);
        assertThat(email.getValue().template()).isEqualTo(EmailTemplate.ORGANIZATION_INVITATION);
        assertThat(email.getValue().params())
            .containsEntry("token", "raw-token")
            .containsEntry("organizationName", "Acme")
            .containsEntry("inviterName", "Jane Doe")
            .containsEntry("role", "ADMIN");

        assertThat(result.email()).isEqualTo("jane@acme.com");
        assertThat(result.expired()).isFalse();
        verify(organizationRepository).lockById(organizationId);
    }

    @Test
    void shouldInviteExistingUserWhoIsNotMember() {
        User existing = TestUsers.user("jane@acme.com");
        givenRequester(OrganizationRole.ADMIN);
        when(userRepository.findByEmail(INVITED)).thenReturn(Optional.of(existing));
        when(membershipRepository.existsByOrganizationIdAndUserId(organizationId, existing.getId())).thenReturn(false);
        when(invitationRepository.findPendingByOrganizationIdAndEmail(organizationId, INVITED)).thenReturn(Optional.empty());
        givenInvitationCanBeSent();

        service.execute(command);

        verify(emailOutbox).enqueue(any());
    }

    @Test
    void shouldReplacePendingInvitationRevokingItFirst() {
        OrganizationInvitation previous = OrganizationInvitation.issue(
            organizationId, INVITED, OrganizationRole.MEMBER, admin.getId(), "old", NOW.minusSeconds(3600), VALIDITY);
        givenRequester(OrganizationRole.ADMIN);
        when(userRepository.findByEmail(INVITED)).thenReturn(Optional.empty());
        when(invitationRepository.findPendingByOrganizationIdAndEmail(organizationId, INVITED)).thenReturn(Optional.of(previous));
        givenInvitationCanBeSent();

        service.execute(command);

        ArgumentCaptor<OrganizationInvitation> saved = ArgumentCaptor.forClass(OrganizationInvitation.class);
        InOrder order = inOrder(invitationRepository);
        order.verify(invitationRepository, org.mockito.Mockito.times(2)).save(saved.capture());
        List<OrganizationInvitation> writes = saved.getAllValues();
        assertThat(writes.get(0)).isSameAs(previous);
        assertThat(previous.getStatus()).isEqualTo(InvitationStatus.REVOKED);
        assertThat(writes.get(1).getStatus()).isEqualTo(InvitationStatus.PENDING);
    }

    @Test
    void shouldRefuseToInviteExistingMember() {
        User member = TestUsers.user("jane@acme.com");
        givenRequester(OrganizationRole.ADMIN);
        when(userRepository.findByEmail(INVITED)).thenReturn(Optional.of(member));
        when(membershipRepository.existsByOrganizationIdAndUserId(organizationId, member.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationMembershipAlreadyExistsException.class);

        verify(invitationRepository, never()).save(any());
        verifyNoInteractions(emailOutbox);
    }

    @Test
    void shouldRejectRequesterWhoIsNotAdministrator() {
        givenRequester(OrganizationRole.MEMBER);

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationAccessDeniedException.class);

        verifyNoInteractions(invitationRepository, emailOutbox);
    }

    @Test
    void shouldRejectWhenOrganizationIsSuspended() {
        organization.suspend(NOW);
        givenRequester(OrganizationRole.ADMIN);

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationSuspendedException.class);

        verifyNoInteractions(invitationRepository, emailOutbox);
    }

    @Test
    void shouldRejectRequesterWithUnverifiedEmail() {
        doThrow(new EmailNotVerifiedException(admin.getId()))
            .when(emailVerificationPolicy).requireVerified(admin.getId());

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(EmailNotVerifiedException.class);

        verifyNoInteractions(membershipRepository, invitationRepository, emailOutbox);
    }
}
