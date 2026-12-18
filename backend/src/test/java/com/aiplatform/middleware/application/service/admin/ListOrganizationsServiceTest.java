package com.aiplatform.middleware.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.in.admin.organization.list.ListOrganizationsQuery;
import com.aiplatform.middleware.application.port.in.admin.organization.list.ListOrganizationsResult;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
class ListOrganizationsServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private UserRepository userRepository;

    private ListOrganizationsService service;
    private User requester;

    @BeforeEach
    void setUp() {
        requester = User.create(new Email("admin@acme.com"), "Ada", "Admin", NOW);
        service = new ListOrganizationsService(organizationRepository, new PlatformAccessPolicy(userRepository));
    }

    @Test
    void shouldReturnRequestedPage() {
        // Given
        requester.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, NOW);
        when(userRepository.findById(requester.getId())).thenReturn(Optional.of(requester));
        Organization acme = Organization.create("Acme", NOW);
        Organization globex = Organization.create("Globex", NOW);
        when(organizationRepository.findPage(1, 2)).thenReturn(List.of(acme, globex));
        when(organizationRepository.count()).thenReturn(5L);

        // When
        ListOrganizationsResult result = service.execute(new ListOrganizationsQuery(requester.getId(), 1, 2));

        // Then
        assertThat(result.items()).extracting(view -> view.name()).containsExactly("Acme", "Globex");
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(5);
        assertThat(result.totalPages()).isEqualTo(3);
    }

    @Test
    void shouldRejectRequesterWhoIsNotPlatformAdmin() {
        when(userRepository.findById(requester.getId())).thenReturn(Optional.of(requester));

        assertThatThrownBy(() -> service.execute(new ListOrganizationsQuery(requester.getId(), 0, 20)))
            .isInstanceOf(PlatformAccessDeniedException.class);

        verify(organizationRepository, never()).findPage(anyInt(), anyInt());
    }

    @ParameterizedTest
    @CsvSource({"-1, 20", "0, 0", "0, 101"})
    void shouldRejectInvalidPaging(int page, int size) {
        UserId requesterId = UserId.generate();

        assertThatThrownBy(() -> new ListOrganizationsQuery(requesterId, page, size))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldComputeTotalPages() {
        assertThat(new ListOrganizationsResult(List.of(), 0, 20, 0).totalPages()).isZero();
        assertThat(new ListOrganizationsResult(List.of(), 0, 20, 20).totalPages()).isEqualTo(1);
        assertThat(new ListOrganizationsResult(List.of(), 0, 20, 21).totalPages()).isEqualTo(2);
    }
}
