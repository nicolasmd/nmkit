package com.aiplatform.middleware.application.service.security;

import java.time.Duration;
import java.util.Objects;

/**
 * Login limits (see {@code app.security.login.*} properties).
 *
 * @param maxFailuresPerAccount failures for one email, within the window, that lock it
 * @param maxFailuresPerIp      failures from one IP address, within the window, that lock it
 * @param failureWindow         period over which failures are counted
 * @param lockDuration          how long a locked email or IP address is refused
 */
public record LoginThrottleSettings(
    int maxFailuresPerAccount,
    int maxFailuresPerIp,
    Duration failureWindow,
    Duration lockDuration
) {

    public LoginThrottleSettings {
        if (maxFailuresPerAccount < 1 || maxFailuresPerIp < 1) {
            throw new IllegalArgumentException("Max failures must be at least 1");
        }
        Objects.requireNonNull(failureWindow);
        Objects.requireNonNull(lockDuration);
        if (failureWindow.isNegative() || failureWindow.isZero()
                || lockDuration.isNegative() || lockDuration.isZero()) {
            throw new IllegalArgumentException("Window and lock duration must be positive");
        }
    }
}
