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

import com.aiplatform.middleware.application.port.in.organization.member.list.GetOrganizationMembersQuery;

class GetOrganizationMembersServiceTest extends OrganizationMemberServiceTestSupport {

    private GetOrganizationMembersService service;

    @BeforeEach
    void setUp() {
        service = new GetOrganizationMembersService(accessPolicy(), membershipRepository, memberViews());
    }

    @Test
    void shouldListMembersWithTheirIdentityInRepositoryOrder() {
        OrganizationMembership requesterMembership = OrganizationMembership.create(
            organizationId, requesterId, OrganizationRole.MEMBER, NOW);
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.of(requesterMembership));
        OrganizationMembership suspended = OrganizationMembership.create(
            organizationId, targetId, OrganizationRole.ADMIN, NOW);
        suspended.suspend(NOW);
        when(membershipRepository.findByOrganizationId(organizationId))
            .thenReturn(List.of(requesterMembership, suspended));
        // The user query does not keep any order
        when(userRepository.findAllByIds(List.of(requesterId, targetId)))
            .thenReturn(List.of(target, requester));

        List<OrganizationMemberView> result = service.execute(
            new GetOrganizationMembersQuery(organizationId, requesterId));

        assertThat(result).extracting(OrganizationMemberView::email)
            .containsExactly("admin@acme.com", "jane@acme.com");
        assertThat(result.get(1).status()).isEqualTo(MembershipStatus.SUSPENDED);
        assertThat(result.get(1).role()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(result.get(1).firstName()).isEqualTo("Jane");
        assertThat(result.get(1).lastName()).isEqualTo("Doe");
        assertThat(result.get(1).organizationId()).isEqualTo(organizationId.value());
    }

    @Test
    void shouldReportNotFoundToNonMember() {
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new GetOrganizationMembersQuery(organizationId, requesterId)))
            .isInstanceOf(OrganizationNotFoundException.class);

        verify(membershipRepository, never()).findByOrganizationId(any());
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldReportNotFoundToSuspendedMember() {
        OrganizationMembership membership = OrganizationMembership.create(
            organizationId, requesterId, OrganizationRole.ADMIN, NOW);
        membership.suspend(NOW);
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.of(membership));

        assertThatThrownBy(() -> service.execute(new GetOrganizationMembersQuery(organizationId, requesterId)))
            .isInstanceOf(OrganizationNotFoundException.class);
    }

    @Test
    void shouldFailLoudlyWhenAMembershipReferencesAMissingUser() {
        OrganizationMembership requesterMembership = givenRequester(OrganizationRole.MEMBER);
        when(membershipRepository.findByOrganizationId(organizationId)).thenReturn(List.of(requesterMembership));
        when(userRepository.findAllByIds(List.of(requesterId))).thenReturn(List.of());

        assertThatThrownBy(() -> service.execute(new GetOrganizationMembersQuery(organizationId, requesterId)))
            .isInstanceOf(IllegalStateException.class);
    }
}
