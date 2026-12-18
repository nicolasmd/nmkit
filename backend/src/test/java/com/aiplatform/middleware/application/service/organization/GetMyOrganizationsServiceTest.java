package com.aiplatform.middleware.application.service.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.assertj.core.groups.Tuple;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsQuery;
import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsResult;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
class GetMyOrganizationsServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationMembershipRepository organizationMembershipRepository;

    private GetMyOrganizationsService service;
    private UserId requesterId;
    private GetMyOrganizationsQuery query;

    private Organization acme;
    private Organization globex;

    @BeforeEach
    void setup() {
        service = new GetMyOrganizationsService(
            organizationRepository,
            organizationMembershipRepository
        );
        requesterId = UserId.generate();
        query = new GetMyOrganizationsQuery(requesterId);

        acme = Organization.create("Acme", NOW);
        globex = Organization.create("Globex", NOW);
    }

    @Test
    void shouldReturnOrganizationsWithRequesterRole() {
        // Given
        when(organizationMembershipRepository.findByUserId(requesterId))
            .thenReturn(List.of(
                membership(acme, OrganizationRole.ADMIN),
                membership(globex, OrganizationRole.MEMBER)
            ));
        when(organizationRepository.findAllByIds(List.of(acme.getId(), globex.getId())))
            .thenReturn(List.of(acme, globex));

        // When
        GetMyOrganizationsResult result = service.execute(query);

        // Then
        assertThat(result.organizations())
            .extracting(GetMyOrganizationsResult.Item::name, GetMyOrganizationsResult.Item::role)
            .containsExactly(
                Tuple.tuple("Acme", OrganizationRole.ADMIN),
                Tuple.tuple("Globex", OrganizationRole.MEMBER)
            );

        GetMyOrganizationsResult.Item first = result.organizations().get(0);
        assertThat(first.id()).isEqualTo(acme.getId().value());
        assertThat(first.status()).isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(first.createdAt()).isEqualTo(NOW);
    }

    @Test
    void shouldExcludeSuspendedMemberships() {
        // Given
        OrganizationMembership suspended = membership(globex, OrganizationRole.MEMBER);
        suspended.suspend(NOW.plusSeconds(60));

        when(organizationMembershipRepository.findByUserId(requesterId))
            .thenReturn(List.of(membership(acme, OrganizationRole.ADMIN), suspended));
        // Only the active membership's organization is requested
        when(organizationRepository.findAllByIds(List.of(acme.getId())))
            .thenReturn(List.of(acme));

        // When
        GetMyOrganizationsResult result = service.execute(query);

        // Then
        assertThat(result.organizations())
            .extracting(GetMyOrganizationsResult.Item::name)
            .containsExactly("Acme");
    }

    @Test
    void shouldReturnEmptyListWhenRequesterHasNoMembership() {
        // Given
        when(organizationMembershipRepository.findByUserId(requesterId))
            .thenReturn(List.of());
        when(organizationRepository.findAllByIds(List.of()))
            .thenReturn(List.of());

        // When
        GetMyOrganizationsResult result = service.execute(query);

        // Then
        assertThat(result.organizations()).isEmpty();
    }

    @Test
    void shouldSkipMembershipWhoseOrganizationIsMissing() {
        // Given: inconsistent data, the organization of one membership is not found
        when(organizationMembershipRepository.findByUserId(requesterId))
            .thenReturn(List.of(
                membership(acme, OrganizationRole.ADMIN),
                membership(globex, OrganizationRole.MEMBER)
            ));
        when(organizationRepository.findAllByIds(List.of(acme.getId(), globex.getId())))
            .thenReturn(List.of(acme));

        // When
        GetMyOrganizationsResult result = service.execute(query);

        // Then
        assertThat(result.organizations())
            .extracting(GetMyOrganizationsResult.Item::name)
            .containsExactly("Acme");
    }

    @Test
    void shouldOnlyReadFromRepositories() {
        // Given
        when(organizationMembershipRepository.findByUserId(requesterId))
            .thenReturn(List.of());
        when(organizationRepository.findAllByIds(List.of()))
            .thenReturn(List.of());

        // When
        service.execute(query);

        // Then
        verify(organizationRepository, never()).save(any());
        verify(organizationMembershipRepository, never()).save(any());
    }

    private OrganizationMembership membership(Organization organization, OrganizationRole role) {
        return OrganizationMembership.create(organization.getId(), requesterId, role, NOW);
    }
}
