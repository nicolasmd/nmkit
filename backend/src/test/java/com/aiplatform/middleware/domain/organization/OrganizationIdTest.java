package com.aiplatform.middleware.domain.organization;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

public class OrganizationIdTest {

    @Test 
    void shouldGenerateOrganizationId() {
        OrganizationId organizationId = OrganizationId.generate();
        assertThat(organizationId.value()).isNotNull();
    }

    @Test 
    void shouldRejectNullId() {
        assertThatNullPointerException()
            .isThrownBy(() -> new OrganizationId(null));
    }

    @Test 
    void shouldAcceptValidUuid() {
        UUID uuid = UUID.randomUUID();
        OrganizationId organizationId = new OrganizationId(uuid);

        assertThat(organizationId.value())
            .isEqualTo(uuid);
    }
}
