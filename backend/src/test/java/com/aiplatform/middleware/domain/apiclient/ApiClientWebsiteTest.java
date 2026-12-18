package com.aiplatform.middleware.domain.apiclient;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.website.WebsiteId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ApiClientWebsiteTest {

    private OrganizationId organizationId;
    private WebsiteId websiteId;
    private ApiClientId apiClientId;
    private Set<ApiScope> apiScopes;
    private Instant now;

    @BeforeEach 
    void setup() {
        this.organizationId = OrganizationId.generate();
        this.websiteId = WebsiteId.generate();
        this.now = Instant.parse("2026-01-01T10:00:00Z");
        this.apiClientId = ApiClientId.generate();
        this.apiScopes = Set.of(ApiScope.COUPONS_CREATE);
    }

    @Test
    void shouldCreateActiveAssignment() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId, 
            this.apiClientId, 
            this.websiteId, 
            this.apiScopes, 
            this.now
        );

        assertThat(apiClientWebsite.getApiClientId()).isEqualTo(this.apiClientId);
        assertThat(apiClientWebsite.getOrganizationId()).isEqualTo(this.organizationId);
        assertThat(apiClientWebsite.getWebsiteId()).isEqualTo(this.websiteId);
        assertThat(apiClientWebsite.getScopes()).containsExactly(ApiScope.COUPONS_CREATE);
        assertThat(apiClientWebsite.getCreatedAt()).isEqualTo(this.now);
        assertThat(apiClientWebsite.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullOrganizationId() {
        assertThatNullPointerException()
            .isThrownBy(() -> ApiClientWebsite.create(
            null,
            this.apiClientId,
            this.websiteId,
            this.apiScopes,
            this.now
        ));
    }

    @Test
    void shouldRejectNullApiClientId() {
        assertThatNullPointerException()
            .isThrownBy(() -> ApiClientWebsite.create(
            this.organizationId,
            null,
            this.websiteId,
            this.apiScopes,
            this.now
        ));
    }

    @Test
    void shouldRejectNullWebsiteId() {
        assertThatNullPointerException()
            .isThrownBy(() -> ApiClientWebsite.create(
            this.organizationId,
            this.apiClientId,
            null,
            this.apiScopes,
            this.now
        ));
    }

    @Test
    void shouldRejectNullScopes() {
        assertThatNullPointerException()
            .isThrownBy(() -> ApiClientWebsite.create(
            this.organizationId,
            this.apiClientId,
            this.websiteId,
            null,
            this.now
        ));
    }

    @Test
    void shouldCreateAssignmentWithEmptyScopes() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId, 
            this.apiClientId, 
            this.websiteId, 
            Set.of(),
            this.now
        );

        assertThat(apiClientWebsite.getScopes()).isEmpty();
    }

    @Test
    void shouldUpdateScopes() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId, 
            this.apiClientId, 
            this.websiteId, 
            this.apiScopes,
            this.now
        );
        
        Set<ApiScope> updatedApiScopes = Set.of(
            ApiScope.CUSTOMERS_READ,
            ApiScope.ORDERS_READ
        );
        apiClientWebsite.updateScopes(updatedApiScopes, this.now);
        assertThat(apiClientWebsite.getScopes()).contains(
            ApiScope.CUSTOMERS_READ,
            ApiScope.ORDERS_READ
        );
    }

    @Test
    void shouldNotUpdateWhenScopesAreIdentical() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId, 
            this.apiClientId, 
            this.websiteId, 
            this.apiScopes,
            this.now
        );
        
        Set<ApiScope> updatedApiScopes = Set.of(
            ApiScope.COUPONS_CREATE
        );
        Instant updatedNow = Instant.parse("2026-10-10T10:00:00Z");
        apiClientWebsite.updateScopes(updatedApiScopes, updatedNow);
        assertThat(apiClientWebsite.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldReturnImmutableScopes() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId, 
            this.apiClientId, 
            this.websiteId, 
            this.apiScopes,
            this.now
        );

        Set<ApiScope> scopes = apiClientWebsite.getScopes();

        assertThatThrownBy(() -> scopes.add(ApiScope.ORDERS_READ))
            .isInstanceOf(UnsupportedOperationException.class);
        assertThat(apiClientWebsite.getScopes()).containsExactly(ApiScope.COUPONS_CREATE);
    }

    @Test
    void shouldNotBeAffectedByExternalModificationOfInputScopes() {
        Set<ApiScope> mutableScopes = EnumSet.of(ApiScope.COUPONS_CREATE);
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId,
            this.apiClientId,
            this.websiteId,
            mutableScopes,
            this.now
        );

        mutableScopes.add(ApiScope.ORDERS_READ);
        assertThat(apiClientWebsite.getScopes()).containsExactly(ApiScope.COUPONS_CREATE);
    }

    @Test
    void shouldSuspendAssignment() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId,
            this.apiClientId,
            this.websiteId,
            this.apiScopes,
            this.now
        );

        apiClientWebsite.suspend(now);
        assertThat(apiClientWebsite.getStatus())
            .isEqualTo(MembershipStatus.SUSPENDED);
    }

    @Test
    void shouldNotAuthorizeSuspendedAssignment() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId,
            this.apiClientId,
            this.websiteId,
            this.apiScopes,
            this.now
        );

        apiClientWebsite.suspend(now);
        assertThat(apiClientWebsite.hasScope(ApiScope.COUPONS_CREATE))
            .isFalse();
    }

    @Test
    void shouldActivateAssignment() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId,
            this.apiClientId,
            this.websiteId,
            this.apiScopes,
            this.now
        );

        apiClientWebsite.suspend(now);
        assertThat(apiClientWebsite.getStatus())
            .isEqualTo(MembershipStatus.SUSPENDED);
        apiClientWebsite.activate(now);
        assertThat(apiClientWebsite.getStatus())
            .isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test
    void shouldAuthorizeGrantedScope() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId,
            this.apiClientId,
            this.websiteId,
            this.apiScopes,
            this.now
        );

        assertThat(apiClientWebsite.hasScope(ApiScope.COUPONS_CREATE));
    }


    @Test
    void shouldRejectUnauthorizedScope() {
        ApiClientWebsite apiClientWebsite = ApiClientWebsite.create(
            this.organizationId,
            this.apiClientId,
            this.websiteId,
            this.apiScopes,
            this.now
        );

        assertThat(apiClientWebsite.hasScope(ApiScope.ORDERS_CANCEL)).isFalse();
    }
}
