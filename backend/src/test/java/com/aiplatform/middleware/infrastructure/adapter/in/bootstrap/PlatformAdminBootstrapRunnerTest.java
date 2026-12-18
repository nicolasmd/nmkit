package com.aiplatform.middleware.infrastructure.adapter.in.bootstrap;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminCommand;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminResult;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminUseCase;

@ExtendWith(MockitoExtension.class)
class PlatformAdminBootstrapRunnerTest {

    @Mock
    private BootstrapPlatformAdminUseCase useCase;

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldDoNothingWhenNoEmailIsConfigured(String email) {
        new PlatformAdminBootstrapRunner(useCase, email).run(new DefaultApplicationArguments());

        verifyNoInteractions(useCase);
    }

    @Test
    void shouldPromoteConfiguredEmail() {
        when(useCase.execute(any())).thenReturn(BootstrapPlatformAdminResult.PROMOTED);

        new PlatformAdminBootstrapRunner(useCase, " admin@acme.com ").run(new DefaultApplicationArguments());

        verify(useCase).execute(new BootstrapPlatformAdminCommand("admin@acme.com"));
    }

    @Test
    void shouldNotFailStartupWhenUserDoesNotExist() {
        when(useCase.execute(any())).thenReturn(BootstrapPlatformAdminResult.USER_NOT_FOUND);

        assertThatCode(() -> new PlatformAdminBootstrapRunner(useCase, "admin@acme.com")
            .run(new DefaultApplicationArguments()))
            .doesNotThrowAnyException();
    }

    @Test
    void shouldNotFailStartupWhenEmailIsInvalid() {
        when(useCase.execute(any())).thenThrow(new IllegalArgumentException("Invalid email"));

        assertThatCode(() -> new PlatformAdminBootstrapRunner(useCase, "not-an-email")
            .run(new DefaultApplicationArguments()))
            .doesNotThrowAnyException();
    }
}
