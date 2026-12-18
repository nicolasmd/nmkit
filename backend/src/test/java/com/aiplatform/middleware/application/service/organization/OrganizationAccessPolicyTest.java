package com.aiplatform.middleware.application.service.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.organization.OrganizationAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
class OrganizationAccessPolicyTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private OrganizationMembershipRepository membershipRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    private Organization organization;

    private OrganizationAccessPolicy policy;
    private OrganizationId organizationId;
    private UserId requesterId;

    @BeforeEach
    void setup() {
        this.policy = new OrganizationAccessPolicy(membershipRepository, organizationRepository);
        this.organization = Organization.create("Acme", NOW);
        this.organizationId = organization.getId();
        this.requesterId = UserId.generate();
    }

    // ---------- requireActiveMember ----------

    @Test
    void shouldReturnMembershipOfActiveMember() {
        OrganizationMembership membership = givenMembership(OrganizationRole.MEMBER);

        assertThat(policy.requireActiveMember(organizationId, requesterId))
            .isSameAs(membership);
    }

    @Test
    void shouldReportNotFoundToNonMember() {
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> policy.requireActiveMember(organizationId, requesterId))
            .isInstanceOf(OrganizationNotFoundException.class);
    }

    @Test
    void shouldReportNotFoundToSuspendedMember() {
        givenMembership(OrganizationRole.ADMIN).suspend(NOW.plusSeconds(60));

        assertThatThrownBy(() -> policy.requireActiveMember(organizationId, requesterId))
            .isInstanceOf(OrganizationNotFoundException.class);
    }

    // ---------- requireManageableOrganization ----------

    @Test
    void shouldReturnOrganizationToActiveAdministrator() {
        givenMembership(OrganizationRole.ADMIN);
        givenOrganization();

        assertThat(policy.requireManageableOrganization(organizationId, requesterId))
            .isSameAs(organization);
    }

    @Test
    void shouldLetAdministratorManageInactiveOrganization() {
        // Organizations are created INACTIVE: their admins must be able to activate them
        givenMembership(OrganizationRole.ADMIN);
        givenOrganization();

        assertThat(policy.requireManageableOrganization(organizationId, requesterId).isActive())
            .isFalse();
    }

    @Test
    void shouldDenyActiveMemberWhoIsNotAdministrator() {
        givenMembership(OrganizationRole.MEMBER);

        assertThatThrownBy(() -> policy.requireManageableOrganization(organizationId, requesterId))
            .isInstanceOf(OrganizationAccessDeniedException.class);

        verifyNoInteractions(organizationRepository);
    }

    @Test
    void shouldReportNotFoundToNonMemberAskingForAdministration() {
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> policy.requireManageableOrganization(organizationId, requesterId))
            .isInstanceOf(OrganizationNotFoundException.class);

        verifyNoInteractions(organizationRepository);
    }

    @Test
    void shouldReportNotFoundToSuspendedAdministrator() {
        // Membership suspension wins over role: 404, not 403
        givenMembership(OrganizationRole.ADMIN).suspend(NOW.plusSeconds(60));

        assertThatThrownBy(() -> policy.requireManageableOrganization(organizationId, requesterId))
            .isInstanceOf(OrganizationNotFoundException.class);
    }

    @Test
    void shouldReportNotFoundWhenOrganizationDoesNotExist() {
        givenMembership(OrganizationRole.ADMIN);
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> policy.requireManageableOrganization(organizationId, requesterId))
            .isInstanceOf(OrganizationNotFoundException.class);
    }

    @Test
    void shouldRejectAdministratorOfSuspendedOrganization() {
        organization.suspend(NOW);
        givenMembership(OrganizationRole.ADMIN);
        givenOrganization();

        assertThatThrownBy(() -> policy.requireManageableOrganization(organizationId, requesterId))
            .isInstanceOf(OrganizationSuspendedException.class);
    }

    @Test
    void shouldNotRevealSuspensionToNonAdministrator() {
        // Role is checked before the organization status
        organization.suspend(NOW);
        givenMembership(OrganizationRole.MEMBER);

        assertThatThrownBy(() -> policy.requireManageableOrganization(organizationId, requesterId))
            .isInstanceOf(OrganizationAccessDeniedException.class);
    }

    private void givenOrganization() {
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
    }

    private OrganizationMembership givenMembership(OrganizationRole role) {
        OrganizationMembership membership =
            OrganizationMembership.create(organizationId, requesterId, role, NOW);
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.of(membership));
        return membership;
    }
}
