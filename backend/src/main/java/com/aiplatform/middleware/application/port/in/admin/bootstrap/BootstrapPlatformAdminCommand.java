package com.aiplatform.middleware.application.port.in.admin.bootstrap;

/**
 * @param email email of an existing user to promote to platform administrator
 */
public record BootstrapPlatformAdminCommand(String email) {
}
