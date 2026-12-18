package com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrganizationMembershipJpaIdTest {

    private UUID organizationId;
    private UUID userId;

    @BeforeEach
    void setup() {
        this.organizationId = UUID.randomUUID();
        this.userId = UUID.randomUUID();
    }

    @Test
    void shouldBeEqualToItself() {
        OrganizationMembershipJpaId id = new OrganizationMembershipJpaId(organizationId, userId);

        assertThat(id).isEqualTo(id);
    }

    @Test
    void shouldBeEqualAndHaveSameHashCodeWhenSameIds() {
        OrganizationMembershipJpaId first = new OrganizationMembershipJpaId(organizationId, userId);
        OrganizationMembershipJpaId second = new OrganizationMembershipJpaId(organizationId, userId);

        assertThat(first).isEqualTo(second);
        assertThat(second).isEqualTo(first);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenOrganizationIdDiffers() {
        OrganizationMembershipJpaId first = new OrganizationMembershipJpaId(organizationId, userId);
        OrganizationMembershipJpaId second = new OrganizationMembershipJpaId(UUID.randomUUID(), userId);

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void shouldNotBeEqualWhenUserIdDiffers() {
        OrganizationMembershipJpaId first = new OrganizationMembershipJpaId(organizationId, userId);
        OrganizationMembershipJpaId second = new OrganizationMembershipJpaId(organizationId, UUID.randomUUID());

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void shouldNotBeEqualWhenIdsAreSwapped() {
        OrganizationMembershipJpaId first = new OrganizationMembershipJpaId(organizationId, userId);
        OrganizationMembershipJpaId swapped = new OrganizationMembershipJpaId(userId, organizationId);

        assertThat(first).isNotEqualTo(swapped);
    }

    @Test
    void shouldNotBeEqualToNullOrOtherType() {
        OrganizationMembershipJpaId id = new OrganizationMembershipJpaId(organizationId, userId);

        assertThat(id.equals(null)).isFalse();
        assertThat(id.equals(organizationId)).isFalse();
    }

    @Test
    void shouldHandleNullFieldsWithoutException() {
        OrganizationMembershipJpaId empty = new OrganizationMembershipJpaId();
        OrganizationMembershipJpaId otherEmpty = new OrganizationMembershipJpaId();
        OrganizationMembershipJpaId filled = new OrganizationMembershipJpaId(organizationId, userId);

        assertThat(empty).isNotEqualTo(filled);
        assertThat(filled).isNotEqualTo(empty);
        assertThat(empty).isEqualTo(otherEmpty);
        assertThat(empty.hashCode()).isEqualTo(otherEmpty.hashCode());
    }

    @Test
    void shouldBeFoundInHashSetWithAnotherInstanceHavingSameIds() {
        Set<OrganizationMembershipJpaId> ids = new HashSet<>();
        ids.add(new OrganizationMembershipJpaId(organizationId, userId));

        assertThat(ids).contains(new OrganizationMembershipJpaId(organizationId, userId));
        assertThat(ids).doesNotContain(new OrganizationMembershipJpaId(organizationId, UUID.randomUUID()));
    }
}
