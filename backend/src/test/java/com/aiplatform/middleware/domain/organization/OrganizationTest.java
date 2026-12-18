package com.aiplatform.middleware.domain.organization;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrganizationTest {

    private Instant now;

    @BeforeEach
    void setUp() {
        this.now = Instant.parse("2026-01-01T10:00:00Z");
    }

    @Test
    void shouldCreateInactiveOrganization() {
        Organization organization =
            Organization.create("Acme", this.now);

        assertThat(organization.getId()).isNotNull();
        assertThat(organization.getName()).isEqualTo("Acme");
        assertThat(organization.getStatus())
            .isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(organization.isActive()).isFalse();
    }

    @Test
    void shouldRejectNullId() {
        assertThatNullPointerException()
            .isThrownBy(() -> new OrganizationId(null));
    }

    @Test
    void shouldRejectBlankName() {
        assertThatThrownBy(() -> Organization.create("   ", this.now))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("name");
    }

    @Test
    void shouldTrimNameWhenCreatingOrganization() {
        Organization organization =
            Organization.create("  Acme  ", this.now);

        assertThat(organization.getName()).isEqualTo("Acme");
    }

    @Test
    void shouldUpdateOrganization() {
        Organization organization =
            Organization.create("Acme", this.now);

        boolean renamed = organization.rename("New Acme", this.now);

        assertThat(renamed).isTrue();
        assertThat(organization.getName()).isEqualTo("New Acme");
    }

    @Test
    void shouldNotChangeNameWhenNewNameIsIdentical() {
        Organization organization =
            Organization.create("Acme", this.now);

        boolean renamed = organization.rename("  Acme  ", now);

        assertThat(renamed).isFalse();
        assertThat(organization.getName()).isEqualTo("Acme");
    }

    @Test
    void shouldNotChangeAnythingWhenDeactivatingInactiveOrganization() {
        Organization organization =
            Organization.create("Acme", this.now);

        boolean deactivated = organization.deactivate(this.now.plusSeconds(60));

        assertThat(deactivated).isFalse();
        assertThat(organization.getStatus())
            .isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(organization.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldDeactivateActiveOrganization() {
        Organization organization =
            Organization.create("Acme", this.now);
        organization.activate(this.now);
        Instant later = this.now.plusSeconds(60);

        boolean deactivated = organization.deactivate(later);

        assertThat(deactivated).isTrue();
        assertThat(organization.getStatus())
            .isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(organization.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldActivateOrganization() {
        Organization organization =
            Organization.create("Acme", this.now);
        Instant later = this.now.plusSeconds(60);

        boolean activated = organization.activate(later);

        assertThat(activated).isTrue();
        assertThat(organization.getStatus())
            .isEqualTo(OrganizationStatus.ACTIVE);
        assertThat(organization.isActive()).isTrue();
        assertThat(organization.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldNotChangeAnythingWhenActivatingActiveOrganization() {
        Organization organization =
            Organization.create("Acme", this.now);
        organization.activate(this.now);

        boolean activated = organization.activate(this.now.plusSeconds(60));

        assertThat(activated).isFalse();
        assertThat(organization.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldUpdateTimestampWhenRenamingOrganization() {
        Organization organization =
            Organization.create("Acme", this.now);

        Instant updatedAt = this.now.plusSeconds(60);

        organization.rename("New Acme", updatedAt);

        assertThat(organization.getUpdatedAt())
            .isEqualTo(updatedAt);
    }

    @Test
    void shouldNotUpdateTimestampWhenRenamingOrganizationWithTheSameName() {
        Organization organization =
            Organization.create("Acme", this.now);

        Instant updatedAt = this.now.plusSeconds(60);

        organization.rename("Acme", updatedAt);

        assertThat(organization.getUpdatedAt())
            .isEqualTo(this.now);
    }

    // ---------- Suspension (platform administration) ----------

    @Test
    void shouldSuspendInactiveOrganization() {
        Organization organization = Organization.create("Acme", now);
        Instant later = now.plusSeconds(60);

        assertThat(organization.suspend(later)).isTrue();
        assertThat(organization.getStatus()).isEqualTo(OrganizationStatus.SUSPENDED);
        assertThat(organization.isSuspended()).isTrue();
        assertThat(organization.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldSuspendActiveOrganization() {
        Organization organization = Organization.create("Acme", now);
        organization.activate(now);

        assertThat(organization.suspend(now.plusSeconds(60))).isTrue();
        assertThat(organization.isActive()).isFalse();
        assertThat(organization.isSuspended()).isTrue();
    }

    @Test
    void shouldNotChangeAnythingWhenAlreadySuspended() {
        Organization organization = Organization.create("Acme", now);
        organization.suspend(now);

        assertThat(organization.suspend(now.plusSeconds(60))).isFalse();
        assertThat(organization.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    void shouldUnsuspendToActive() {
        Organization organization = Organization.create("Acme", now);
        organization.suspend(now);
        Instant later = now.plusSeconds(60);

        assertThat(organization.unsuspend(later)).isTrue();
        assertThat(organization.getStatus()).isEqualTo(OrganizationStatus.ACTIVE);
        assertThat(organization.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldNotChangeAnythingWhenUnsuspendingOrganizationThatIsNotSuspended() {
        Organization organization = Organization.create("Acme", now);

        assertThat(organization.unsuspend(now.plusSeconds(60))).isFalse();
        assertThat(organization.getStatus()).isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(organization.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    void shouldNotLiftSuspensionByActivating() {
        Organization organization = Organization.create("Acme", now);
        organization.suspend(now);

        assertThatThrownBy(() -> organization.activate(now.plusSeconds(60)))
            .isInstanceOf(IllegalStateException.class);
        assertThat(organization.isSuspended()).isTrue();
    }

    @Test
    void shouldNotLiftSuspensionByDeactivating() {
        Organization organization = Organization.create("Acme", now);
        organization.suspend(now);

        assertThatThrownBy(() -> organization.deactivate(now.plusSeconds(60)))
            .isInstanceOf(IllegalStateException.class);
        assertThat(organization.isSuspended()).isTrue();
    }
}
