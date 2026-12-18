package com.aiplatform.middleware.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminCommand;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminResult;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.support.RecordingAuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;

@ExtendWith(MockitoExtension.class)
class BootstrapPlatformAdminServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Email EMAIL = new Email("admin@acme.com");

    @Mock
    private UserRepository userRepository;

    private BootstrapPlatformAdminService service;
    private User user;
    private final RecordingAuditLog auditLog = new RecordingAuditLog();

    @BeforeEach
    void setUp() {
        service = new BootstrapPlatformAdminService(userRepository, Clock.fixed(NOW, ZoneOffset.UTC), auditLog);
        user = User.create(EMAIL, "Ada", "Admin", NOW.minusSeconds(3600));
    }

    @Test
    void shouldPromoteExistingUser() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        BootstrapPlatformAdminResult result = service.execute(new BootstrapPlatformAdminCommand("Admin@Acme.com"));

        assertThat(result).isEqualTo(BootstrapPlatformAdminResult.PROMOTED);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().isPlatformAdmin()).isTrue();
        assertThat(captor.getValue().getUpdatedAt()).isEqualTo(NOW);
        assertThat(auditLog.single().action()).isEqualTo(AuditAction.PLATFORM_ADMIN_BOOTSTRAPPED);
        assertThat(auditLog.single().actorId()).isEmpty();
        assertThat(auditLog.single().details()).containsEntry("source", "bootstrap");
    }

    @Test
    void shouldNotSaveWhenUserIsAlreadyPlatformAdmin() {
        user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, NOW.minusSeconds(60));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        BootstrapPlatformAdminResult result = service.execute(new BootstrapPlatformAdminCommand("admin@acme.com"));

        assertThat(result).isEqualTo(BootstrapPlatformAdminResult.ALREADY_ADMIN);
        verify(userRepository, never()).save(any());
        assertThat(auditLog.events()).isEmpty();
    }

    @Test
    void shouldReportUnknownUserWithoutSaving() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        BootstrapPlatformAdminResult result = service.execute(new BootstrapPlatformAdminCommand("admin@acme.com"));

        assertThat(result).isEqualTo(BootstrapPlatformAdminResult.USER_NOT_FOUND);
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidEmail() {
        assertThatThrownBy(() -> service.execute(new BootstrapPlatformAdminCommand("not-an-email")))
            .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(userRepository);
    }
}
