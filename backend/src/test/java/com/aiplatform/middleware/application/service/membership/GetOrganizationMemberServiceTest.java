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

import com.aiplatform.middleware.application.port.in.organization.member.get.GetOrganizationMemberQuery;

class GetOrganizationMemberServiceTest extends OrganizationMemberServiceTestSupport {

    private GetOrganizationMemberService service;
    private GetOrganizationMemberQuery query;

    @BeforeEach
    void setUp() {
        service = new GetOrganizationMemberService(accessPolicy(), membershipRepository, memberViews());
        query = new GetOrganizationMemberQuery(organizationId, requesterId, targetId);
    }

    @Test
    void shouldReturnSuspendedMemberToAnyActiveMember() {
        givenRequester(OrganizationRole.MEMBER);
        givenTarget(OrganizationRole.MEMBER, MembershipStatus.SUSPENDED);
        givenUserCanBeLoaded(target);

        OrganizationMemberView result = service.execute(query);

        assertThat(result.userId()).isEqualTo(targetId.value());
        assertThat(result.email()).isEqualTo("jane@acme.com");
        assertThat(result.status()).isEqualTo(MembershipStatus.SUSPENDED);
    }

    @Test
    void shouldReportMemberNotFound() {
        givenRequester(OrganizationRole.MEMBER);
        givenTargetIsNotMember();

        assertThatThrownBy(() -> service.execute(query))
            .isInstanceOf(OrganizationMemberNotFoundException.class);
    }

    @Test
    void shouldReportOrganizationNotFoundToNonMember() {
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(query))
            .isInstanceOf(OrganizationNotFoundException.class);

        verify(membershipRepository, never()).findByOrganizationIdAndUserId(organizationId, targetId);
    }
}
