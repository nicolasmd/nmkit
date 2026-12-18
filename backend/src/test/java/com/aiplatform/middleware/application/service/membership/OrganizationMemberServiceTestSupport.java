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

/**
 * Common fixture of the member service tests: a real
 * {@link OrganizationAccessPolicy} on mocked repositories, an organization,
 * an ADMIN requester and a target user.
 */
@ExtendWith(MockitoExtension.class)
abstract class OrganizationMemberServiceTestSupport {

    static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    static final Instant LATER = Instant.parse("2026-02-01T10:00:00Z");

    @Mock
    OrganizationMembershipRepository membershipRepository;

    @Mock
    OrganizationRepository organizationRepository;

    @Mock
    UserRepository userRepository;

    @Mock
    EmailVerificationPolicy emailVerificationPolicy;

    final Clock clock = Clock.fixed(LATER, ZoneOffset.UTC);

    Organization organization;
    OrganizationId organizationId;
    User requester;
    UserId requesterId;
    User target;
    UserId targetId;

    @BeforeEach
    void setUpFixture() {
        organization = Organization.create("Acme", NOW);
        organizationId = organization.getId();
        requester = TestUsers.user("admin@acme.com");
        requesterId = requester.getId();
        target = TestUsers.user("jane@acme.com");
        targetId = target.getId();
    }

    OrganizationAccessPolicy accessPolicy() {
        return new OrganizationAccessPolicy(membershipRepository, organizationRepository);
    }

    OrganizationMemberViews memberViews() {
        return new OrganizationMemberViews(userRepository);
    }

    /** Stubs the requester's membership; administrators also get the organization loaded. */
    OrganizationMembership givenRequester(OrganizationRole role) {
        OrganizationMembership membership = OrganizationMembership.create(organizationId, requesterId, role, NOW);
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.of(membership));
        if (role == OrganizationRole.ADMIN) {
            when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        }
        return membership;
    }

    OrganizationMembership givenTarget(OrganizationRole role, MembershipStatus status) {
        OrganizationMembership membership = OrganizationMembership.create(organizationId, targetId, role, NOW);
        if (status == MembershipStatus.SUSPENDED) {
            membership.suspend(NOW);
        }
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, targetId))
            .thenReturn(Optional.of(membership));
        return membership;
    }

    void givenTargetIsNotMember() {
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, targetId))
            .thenReturn(Optional.empty());
    }

    void givenUserCanBeLoaded(User user) {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
    }
}
