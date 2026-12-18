package com.aiplatform.middleware.application.service.membership;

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
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.organization.CannotSuspendYourselfException;
import com.aiplatform.middleware.application.port.in.organization.LastOrganizationAdministratorException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMemberNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.user.EmailNotVerifiedException;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.support.TestUsers;

import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleCommand;

class ChangeOrganizationMemberRoleServiceTest extends OrganizationMemberServiceTestSupport {

    private ChangeOrganizationMemberRoleService service;

    @BeforeEach
    void setUp() {
        service = new ChangeOrganizationMemberRoleService(
            accessPolicy(), emailVerificationPolicy, organizationRepository,
            membershipRepository, memberViews(), clock);
    }

    private ChangeOrganizationMemberRoleCommand command(UserId userId, OrganizationRole role) {
        return new ChangeOrganizationMemberRoleCommand(organizationId, requesterId, userId, role);
    }

    @Test
    void shouldPromoteMemberToAdministrator() {
        givenRequester(OrganizationRole.ADMIN);
        OrganizationMembership membership = givenTarget(OrganizationRole.MEMBER, MembershipStatus.ACTIVE);
        givenUserCanBeLoaded(target);

        OrganizationMemberView result = service.execute(command(targetId, OrganizationRole.ADMIN));

        verify(membershipRepository).save(membership);
        assertThat(membership.getRole()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(membership.getUpdatedAt()).isEqualTo(LATER);
        assertThat(result.role()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(result.email()).isEqualTo("jane@acme.com");
        // Promoting never removes an administrator: no count needed
        verify(membershipRepository, never()).countActiveAdministrators(any());
    }

    @Test
    void shouldNotSaveWhenRoleIsUnchanged() {
        givenRequester(OrganizationRole.ADMIN);
        givenTarget(OrganizationRole.MEMBER, MembershipStatus.ACTIVE);
        givenUserCanBeLoaded(target);

        service.execute(command(targetId, OrganizationRole.MEMBER));

        verify(membershipRepository, never()).save(any());
    }

    @Test
    void shouldRejectDemotingTheLastAdministratorEvenThemselves() {
        givenRequester(OrganizationRole.ADMIN);
        when(membershipRepository.countActiveAdministrators(organizationId)).thenReturn(1L);

        assertThatThrownBy(() -> service.execute(command(requesterId, OrganizationRole.MEMBER)))
            .isInstanceOf(LastOrganizationAdministratorException.class);

        verify(membershipRepository, never()).save(any());
    }

    @Test
    void shouldLetAdministratorDemoteThemselvesWhenAnotherOneRemains() {
        OrganizationMembership requesterMembership = givenRequester(OrganizationRole.ADMIN);
        when(membershipRepository.countActiveAdministrators(organizationId)).thenReturn(2L);
        givenUserCanBeLoaded(requester);

        OrganizationMemberView result = service.execute(command(requesterId, OrganizationRole.MEMBER));

        assertThat(result.role()).isEqualTo(OrganizationRole.MEMBER);
        // The lock must be held before counting, or two demotions could both pass
        InOrder order = inOrder(organizationRepository, membershipRepository);
        order.verify(organizationRepository).lockById(organizationId);
        order.verify(membershipRepository).countActiveAdministrators(organizationId);
        order.verify(membershipRepository).save(requesterMembership);
    }

    @Test
    void shouldNotCountAdministratorsWhenDemotingASuspendedAdministrator() {
        givenRequester(OrganizationRole.ADMIN);
        OrganizationMembership membership = givenTarget(OrganizationRole.ADMIN, MembershipStatus.SUSPENDED);
        givenUserCanBeLoaded(target);

        service.execute(command(targetId, OrganizationRole.MEMBER));

        verify(membershipRepository, never()).countActiveAdministrators(any());
        verify(membershipRepository).save(membership);
    }

    @Test
    void shouldReportUnknownMember() {
        givenRequester(OrganizationRole.ADMIN);
        givenTargetIsNotMember();

        assertThatThrownBy(() -> service.execute(command(targetId, OrganizationRole.ADMIN)))
            .isInstanceOf(OrganizationMemberNotFoundException.class);
    }

    @Test
    void shouldRejectRequesterWhoIsNotAdministrator() {
        givenRequester(OrganizationRole.MEMBER);

        assertThatThrownBy(() -> service.execute(command(targetId, OrganizationRole.ADMIN)))
            .isInstanceOf(OrganizationAccessDeniedException.class);

        verify(organizationRepository, never()).lockById(any());
        verify(membershipRepository, never()).save(any());
    }

    @Test
    void shouldRejectWhenOrganizationIsSuspended() {
        organization.suspend(NOW);
        givenRequester(OrganizationRole.ADMIN);

        assertThatThrownBy(() -> service.execute(command(targetId, OrganizationRole.ADMIN)))
            .isInstanceOf(OrganizationSuspendedException.class);

        verify(membershipRepository, never()).save(any());
    }

    @Test
    void shouldRejectRequesterWithUnverifiedEmailBeforeAnyLookup() {
        doThrow(new EmailNotVerifiedException(requesterId))
            .when(emailVerificationPolicy).requireVerified(requesterId);

        assertThatThrownBy(() -> service.execute(command(targetId, OrganizationRole.ADMIN)))
            .isInstanceOf(EmailNotVerifiedException.class);

        verifyNoInteractions(membershipRepository, organizationRepository, userRepository);
    }
}
