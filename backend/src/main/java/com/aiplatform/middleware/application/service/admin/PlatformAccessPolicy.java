package com.aiplatform.middleware.application.service.admin;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Access rule shared by every platform administration use case.
 * <p>
 * The {@code /api/admin/**} URL guard relies on the authorities stored in the
 * session. This policy re-reads the user from the database, so a revoked or
 * deactivated administrator loses access immediately, and a misconfigured URL
 * guard cannot open an admin use case to everyone.
 */
public class PlatformAccessPolicy {

    private final UserRepository userRepository;

    public PlatformAccessPolicy(UserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository);
    }

    /**
     * @return the requester, an active platform administrator
     * @throws PlatformAccessDeniedException if the requester is unknown,
     *         inactive or not a platform administrator
     */
    public User requirePlatformAdmin(UserId requesterId) {
        return userRepository.findById(requesterId)
            .filter(User::isActive)
            .filter(User::isPlatformAdmin)
            .orElseThrow(() -> new PlatformAccessDeniedException(requesterId));
    }
}
