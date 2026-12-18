package com.aiplatform.middleware.domain.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

public class OrganizationMembershipTest {
    
    private OrganizationId organizationId;
    private UserId userId;
    private Instant now;

    @BeforeEach
    void setUp() {
        this.organizationId = new OrganizationId(UUID.randomUUID());
        this.userId = new UserId(UUID.randomUUID());
        this.now = Instant.parse("2026-01-01T10:00:00Z");
    }

    @Test 
    void shouldCreateActiveMembership() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId,
            this.userId,
            OrganizationRole.ADMIN,
            this.now
        );

        assertThat(membership.getOrganizationId()).isEqualTo(this.organizationId);
        assertThat(membership.getUserId()).isEqualTo(this.userId);
        assertThat(membership.getRole()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(membership.getCreatedAt()).isEqualTo(this.now);
        assertThat(membership.getUpdatedAt()).isEqualTo(this.now);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test
    void shouldRejectNullOrganizationId() {
        assertThatNullPointerException()
            .isThrownBy(() -> OrganizationMembership.create(
            null,
            this.userId,
            OrganizationRole.ADMIN,
            this.now
        ));
    }

    @Test 
    void shouldRejectNullUserId() {
        assertThatNullPointerException()
            .isThrownBy(() -> OrganizationMembership.create(
            this.organizationId,
            null,
            OrganizationRole.ADMIN,
            this.now
        ));
    }

    @Test 
    void shouldRejectNullRole() {
        assertThatNullPointerException()
            .isThrownBy(() -> OrganizationMembership.create(
            this.organizationId,
            this.userId,
            null,
            this.now
        ));
    }

    @Test 
    void shouldChangeRole() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId,
            this.userId,
            OrganizationRole.ADMIN,
            this.now
        );
        assertThat(membership.getRole()).isEqualTo(OrganizationRole.ADMIN);
        membership.changeRole(OrganizationRole.MEMBER, now);
        assertThat(membership.getRole()).isEqualTo(OrganizationRole.MEMBER);
        membership.changeRole(OrganizationRole.ADMIN, now);
        assertThat(membership.getRole()).isEqualTo(OrganizationRole.ADMIN);
    }

    @Test 
    void shouldNotChangeRoleWhenIdentical() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId,
            this.userId,
            OrganizationRole.ADMIN,
            this.now
        );

        Instant nowUpdated = Instant.parse("2026-10-10T10:00:00Z");
        membership.changeRole(OrganizationRole.ADMIN, nowUpdated);
        assertThat(membership.getRole()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(membership.getUpdatedAt()).isEqualTo(this.now);
    }
    

    @Test 
    void shouldSuspendMembership() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId,
            this.userId,
            OrganizationRole.ADMIN,
            this.now
        );

        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
        membership.suspend(now);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.SUSPENDED);
    }

    @Test 
    void shouldReactivateMembership() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId,
            this.userId,
            OrganizationRole.ADMIN,
            this.now
        );

        membership.suspend(now);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.SUSPENDED);
        membership.reactivate(now);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test 
    void shouldIdentifyAdministrator() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId,
            this.userId,
            OrganizationRole.ADMIN,
            this.now
        );

        assertThat(membership.isAdministrator()).isTrue();
    }

    @Test 
    void shouldUpdateTimestampWhenChangingRole() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId,
            this.userId,
            OrganizationRole.ADMIN,
            this.now
        );

        Instant nowUpdated = Instant.parse("2026-10-10T10:00:00Z");
        membership.changeRole(OrganizationRole.MEMBER, nowUpdated);
        assertThat(membership.getUpdatedAt()).isEqualTo(nowUpdated);
    }

    @Test
    void shouldReportWhetherRoleChanged() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId, this.userId, OrganizationRole.ADMIN, this.now);

        assertThat(membership.changeRole(OrganizationRole.ADMIN, now)).isFalse();
        assertThat(membership.changeRole(OrganizationRole.MEMBER, now)).isTrue();
    }

    @Test
    void shouldReportWhetherSuspended() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId, this.userId, OrganizationRole.MEMBER, this.now);
        Instant later = Instant.parse("2026-10-10T10:00:00Z");

        assertThat(membership.suspend(later)).isTrue();
        assertThat(membership.getUpdatedAt()).isEqualTo(later);
        assertThat(membership.isActive()).isFalse();
        assertThat(membership.suspend(Instant.parse("2026-11-11T10:00:00Z"))).isFalse();
        assertThat(membership.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldReportWhetherReactivated() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId, this.userId, OrganizationRole.MEMBER, this.now);
        Instant later = Instant.parse("2026-10-10T10:00:00Z");

        assertThat(membership.reactivate(later)).isFalse();
        assertThat(membership.getUpdatedAt()).isEqualTo(this.now);

        membership.suspend(this.now);
        assertThat(membership.reactivate(later)).isTrue();
        assertThat(membership.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldNotTreatSuspendedAdminAsAdministrator() {
        OrganizationMembership membership = OrganizationMembership.create(
            this.organizationId, this.userId, OrganizationRole.ADMIN, this.now);

        membership.suspend(this.now);

        assertThat(membership.isAdministrator()).isFalse();
    }
}
