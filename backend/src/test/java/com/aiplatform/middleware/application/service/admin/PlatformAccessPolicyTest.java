package com.aiplatform.middleware.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
class PlatformAccessPolicyTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    private PlatformAccessPolicy policy;
    private User user;

    @BeforeEach
    void setUp() {
        policy = new PlatformAccessPolicy(userRepository);
        user = User.create(new Email("admin@acme.com"), "Ada", "Admin", NOW);
    }

    @Test
    void shouldReturnActivePlatformAdministrator() {
        user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, NOW);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThat(policy.requirePlatformAdmin(user.getId())).isSameAs(user);
    }

    @Test
    void shouldDenyUserWithoutPlatformRole() {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> policy.requirePlatformAdmin(user.getId()))
            .isInstanceOf(PlatformAccessDeniedException.class);
    }

    @Test
    void shouldDenyInactivePlatformAdministrator() {
        user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, NOW);
        user.deactivate(NOW);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> policy.requirePlatformAdmin(user.getId()))
            .isInstanceOf(PlatformAccessDeniedException.class);
    }

    @Test
    void shouldDenyUnknownUser() {
        UserId unknown = UserId.generate();
        when(userRepository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> policy.requirePlatformAdmin(unknown))
            .isInstanceOf(PlatformAccessDeniedException.class);
    }
}
