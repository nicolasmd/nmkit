package com.aiplatform.middleware.application.service.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.organization.get.GetOrganizationQuery;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
public class GetOrganizationServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationMembershipRepository organizationMembershipRepository;

    private Organization organization;
    private OrganizationId organizationId;
    private UserId requesterId;
    private GetOrganizationQuery query;
    private GetOrganizationService service;

    @BeforeEach
    void setup() {
        this.organization = Organization.create("Acme", CREATED_AT);
        this.organizationId = organization.getId();
        this.requesterId = UserId.generate();
        this.query = new GetOrganizationQuery(organizationId, requesterId);

        this.service = new GetOrganizationService(
            organizationRepository,
            new OrganizationAccessPolicy(organizationMembershipRepository, organizationRepository)
        );
    }

    @Test
    void shouldReturnOrganizationWhenRequesterIsActiveMember() {
        // Given
        givenMembership(activeMembership());
        when(organizationRepository.findById(organizationId))
            .thenReturn(Optional.of(organization));

        // When
        OrganizationView result = service.execute(query);

        // Then
        assertThat(result.id()).isEqualTo(organizationId.value());
        assertThat(result.name()).isEqualTo("Acme");
        assertThat(result.status()).isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(result.createdAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void shouldOnlyReadFromRepositories() {
        // Given
        givenMembership(activeMembership());
        when(organizationRepository.findById(organizationId))
            .thenReturn(Optional.of(organization));

        // When
        service.execute(query);

        // Then: a query must not modify anything (no save)
        verify(organizationRepository).findById(organizationId);
        verifyNoMoreInteractions(organizationRepository);
        verify(organizationMembershipRepository, never()).save(any());
    }

    @Test
    void shouldReportNotFoundWhenRequesterIsNotMember() {
        // Given
        when(organizationMembershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> service.execute(query))
            .isInstanceOf(OrganizationNotFoundException.class);

        // The organization is not even loaded for a non-member
        verify(organizationRepository, never()).findById(any());
    }

    @Test
    void shouldReportNotFoundWhenMembershipIsSuspended() {
        // Given
        OrganizationMembership suspended = activeMembership();
        suspended.suspend(CREATED_AT.plusSeconds(60));
        givenMembership(suspended);

        // When / Then
        assertThatThrownBy(() -> service.execute(query))
            .isInstanceOf(OrganizationNotFoundException.class);

        verify(organizationRepository, never()).findById(any());
    }

    @Test
    void shouldThrowWhenOrganizationDoesNotExist() {
        // Given
        givenMembership(activeMembership());
        when(organizationRepository.findById(organizationId))
            .thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> service.execute(query))
            .isInstanceOf(OrganizationNotFoundException.class)
            .hasMessageContaining(organizationId.value().toString());
    }

    private OrganizationMembership activeMembership() {
        return OrganizationMembership.create(
            organizationId,
            requesterId,
            OrganizationRole.MEMBER,
            CREATED_AT
        );
    }

    private void givenMembership(OrganizationMembership membership) {
        when(organizationMembershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.of(membership));
    }
}
