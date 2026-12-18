package com.aiplatform.middleware.application.port.in.admin.bootstrap;

public enum BootstrapPlatformAdminResult {
    /** The user has just been granted the platform administrator role. */
    PROMOTED,
    /** The user was already a platform administrator; nothing changed. */
    ALREADY_ADMIN,
    /** No user has this email; nothing changed. */
    USER_NOT_FOUND
}
