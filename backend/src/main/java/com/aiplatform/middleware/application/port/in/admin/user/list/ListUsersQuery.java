package com.aiplatform.middleware.application.port.in.admin.user.list;

import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.domain.user.UserStatus;

/**
 * @param requesterId       platform administrator asking for the list
 * @param text              case-insensitive "contains" on email, first or last name
 * @param status            only users with this status
 * @param platformAdminOnly only platform administrators
 * @param page              zero-based page index
 * @param size              page size, between 1 and {@value #MAX_SIZE}
 */
public record ListUsersQuery(
    UserId requesterId,
    Optional<String> text,
    Optional<UserStatus> status,
    boolean platformAdminOnly,
    int page,
    int size
) {

    public static final int MAX_SIZE = 100;
    public static final int MAX_TEXT_LENGTH = 100;

    public ListUsersQuery {
        Objects.requireNonNull(requesterId, "Requester id is required");
        Objects.requireNonNull(text);
        Objects.requireNonNull(status);

        text = text.map(String::trim).filter(value -> !value.isEmpty());
        if (text.isPresent() && text.get().length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("Search text must be at most " + MAX_TEXT_LENGTH + " characters");
        }

        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or positive");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_SIZE);
        }
    }
}
