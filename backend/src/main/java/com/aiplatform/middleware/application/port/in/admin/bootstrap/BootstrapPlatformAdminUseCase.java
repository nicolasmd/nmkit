package com.aiplatform.middleware.application.port.in.admin.bootstrap;

/**
 * Promotes an existing user to platform administrator, without any requester.
 * <p>
 * Only meant for the startup bootstrap (the very first administrator, set by
 * configuration). It is never exposed through the HTTP API.
 * Idempotent: running it again changes nothing.
 */
public interface BootstrapPlatformAdminUseCase {

    BootstrapPlatformAdminResult execute(BootstrapPlatformAdminCommand command);
}
