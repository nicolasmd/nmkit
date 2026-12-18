package com.aiplatform.middleware.domain.apiclient;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.aiplatform.middleware.domain.organization.OrganizationId;

public class ApiClientTest {
    private OrganizationId organizationId;
    private Instant now;

    @BeforeEach 
    void setup() {
        this.organizationId = OrganizationId.generate();
        this.now = Instant.parse("2026-01-01T10:00:00Z");
    }

    @Test 
    void shouldCreateActiveApiClient() {
        ApiClient apiClient = ApiClient.create(
            this.organizationId,
            "AcmeClient",
            this.now
        );

        assertThat(apiClient.getOrganizationId()).isEqualTo(this.organizationId);
        assertThat(apiClient.getName()).isEqualTo("AcmeClient");
        assertThat(apiClient.getStatus()).isEqualTo(ApiClientStatus.ACTIVE);
        assertThat(apiClient.getCreatedAt()).isEqualTo(this.now);
        assertThat(apiClient.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test 
    void shouldRejectNullOrganizationId() {
        assertThatNullPointerException()
            .isThrownBy(() -> ApiClient.create(
            null,
            "AcmeClient",
            this.now
        ));
    }

    @Test 
    void shouldRejectNullName() {
        assertThatNullPointerException()
            .isThrownBy(() -> ApiClient.create(
            this.organizationId,
            null,
            this.now
        ));
    }

    @Test 
    void shouldRenameApiClient() {
        ApiClient apiClient = ApiClient.create(
            this.organizationId,
            "AcmeClient",
            this.now
        );
        
        assertThat(apiClient.getName()).isEqualTo("AcmeClient");
        apiClient.rename("updatedAcmeClient", this.now);
        assertThat(apiClient.getName()).isEqualTo("updatedAcmeClient");
    }

    @Test 
    void shouldRejectRenameWithNullName() {
        ApiClient apiClient = ApiClient.create(
            this.organizationId,
            "AcmeClient",
            this.now
        );
        
        assertThatNullPointerException()
            .isThrownBy(() -> apiClient.rename(null, this.now));
    }

    @Test 
    void shouldRevokeApiClient() {
        ApiClient apiClient = ApiClient.create(
            this.organizationId,
            "AcmeClient",
            this.now
        );
        
        assertThat(apiClient.getStatus()).isEqualTo(ApiClientStatus.ACTIVE);
        apiClient.revoke(this.now);
        assertThat(apiClient.getStatus()).isEqualTo(ApiClientStatus.REVOKED);
    }

    @Test 
    void shouldIdentifyActiveStatus() {
        ApiClient apiClient = ApiClient.create(
            this.organizationId,
            "AcmeClient",
            this.now
        );
        
        assertThat(apiClient.getStatus()).isEqualTo(ApiClientStatus.ACTIVE);
        assertThat(apiClient.isActive()).isTrue();
    }
}
