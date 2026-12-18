package com.aiplatform.middleware.infrastructure.adapter.in.bootstrap;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminCommand;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminResult;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminUseCase;

/**
 * Promotes the user named by {@code app.bootstrap.platform-admin-email}
 * (env {@code PLATFORM_ADMIN_EMAIL}) to platform administrator at startup.
 * <p>
 * This is the only way to create the first administrator: the role is never
 * granted through the public API. The user must already exist (register
 * first, then restart). Running it again changes nothing. Startup never
 * fails because of it: problems are logged.
 */
public class PlatformAdminBootstrapRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlatformAdminBootstrapRunner.class);

    private final BootstrapPlatformAdminUseCase bootstrapPlatformAdminUseCase;
    private final String platformAdminEmail;

    public PlatformAdminBootstrapRunner(
        BootstrapPlatformAdminUseCase bootstrapPlatformAdminUseCase,
        String platformAdminEmail
    ) {
        this.bootstrapPlatformAdminUseCase = Objects.requireNonNull(bootstrapPlatformAdminUseCase);
        this.platformAdminEmail = platformAdminEmail;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (platformAdminEmail == null || platformAdminEmail.isBlank()) {
            return;
        }

        try {
            BootstrapPlatformAdminResult result = bootstrapPlatformAdminUseCase.execute(
                new BootstrapPlatformAdminCommand(platformAdminEmail.trim()));

            switch (result) {
                case PROMOTED -> LOGGER.info("Platform admin bootstrap: user promoted to platform administrator");
                case ALREADY_ADMIN -> LOGGER.debug("Platform admin bootstrap: user is already a platform administrator");
                case USER_NOT_FOUND -> LOGGER.warn(
                    "Platform admin bootstrap: no user with the configured email; register it, then restart");
            }
        } catch (IllegalArgumentException exception) {
            LOGGER.warn("Platform admin bootstrap: the configured email is invalid", exception);
        }
    }
}
