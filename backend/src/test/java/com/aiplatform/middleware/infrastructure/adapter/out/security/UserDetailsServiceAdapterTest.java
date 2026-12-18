package com.aiplatform.middleware.infrastructure.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.domain.user.UserStatus;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceAdapterTest {

    private static final String PASSWORD_HASH = "$argon2id$hashed";
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserCredentialRepository userCredentialRepository;

    private UserDetailsServiceAdapter adapter;
    private Email email;

    @BeforeEach
    void setup() {
        this.adapter = new UserDetailsServiceAdapter(
            this.userRepository,
            this.userCredentialRepository
        );
        this.email = new Email("johndoe@acme.com");
    }

    private User user(UserStatus status) {
        return User.reconstitute(
            UserId.generate(),
            this.email,
            "John",
            "Doe",
            status,
            null,
            null,
            null,
            NOW,
            NOW
        );
    }

    @Test
    void shouldLoadActiveUserWithPasswordHash() {
        User user = user(UserStatus.ACTIVE);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(userCredentialRepository.findPasswordHashByUserId(user.getId()))
            .thenReturn(Optional.of(PASSWORD_HASH));

        UserDetails details = adapter.loadUserByUsername("JohnDoe@Acme.com");

        assertThat(details).isInstanceOf(AuthenticatedUser.class);
        AuthenticatedUser authenticatedUser = (AuthenticatedUser) details;
        assertThat(authenticatedUser.getUserId()).isEqualTo(user.getId());
        assertThat(authenticatedUser.getEmail()).isEqualTo(email);
        assertThat(authenticatedUser.getUsername()).isEqualTo("johndoe@acme.com");
        assertThat(authenticatedUser.getPassword()).isEqualTo(PASSWORD_HASH);
        assertThat(authenticatedUser.isEnabled()).isTrue();
        assertThat(authenticatedUser.getAuthorities()).isEmpty();
    }

    @Test
    void shouldGrantPlatformAdminAuthorityToPlatformAdministrator() {
        User user = user(UserStatus.ACTIVE);
        user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, NOW);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(userCredentialRepository.findPasswordHashByUserId(user.getId()))
            .thenReturn(Optional.of(PASSWORD_HASH));

        AuthenticatedUser details = (AuthenticatedUser) adapter.loadUserByUsername("johndoe@acme.com");

        assertThat(details.isPlatformAdmin()).isTrue();
        assertThat(details.getAuthorities())
            .extracting(GrantedAuthority::getAuthority)
            .containsExactly("ROLE_PLATFORM_ADMIN");
    }

    @Test
    void shouldLoadInactiveUserAsDisabled() {
        User user = user(UserStatus.INACTIVE);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(userCredentialRepository.findPasswordHashByUserId(user.getId()))
            .thenReturn(Optional.of(PASSWORD_HASH));

        UserDetails details = adapter.loadUserByUsername("johndoe@acme.com");

        assertThat(details.isEnabled()).isFalse();
    }

    @Test
    void shouldThrowWhenUserNotFound() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adapter.loadUserByUsername("johndoe@acme.com"))
            .isInstanceOf(UsernameNotFoundException.class);

        verifyNoInteractions(userCredentialRepository);
    }

    @Test
    void shouldThrowWhenCredentialsNotFound() {
        User user = user(UserStatus.ACTIVE);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(userCredentialRepository.findPasswordHashByUserId(any(UserId.class)))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> adapter.loadUserByUsername("johndoe@acme.com"))
            .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void shouldThrowWhenUsernameIsNotAValidEmail() {
        assertThatThrownBy(() -> adapter.loadUserByUsername("not-an-email"))
            .isInstanceOf(UsernameNotFoundException.class);

        verifyNoInteractions(userRepository, userCredentialRepository);
    }
}
