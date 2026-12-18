package com.aiplatform.middleware.application.port.out.user;

import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.domain.user.UserStatus;

/**
 * Filters of the user list; each empty criterion matches everything.
 *
 * @param text              case-insensitive "contains" on email, first name or last name
 * @param status            exact status
 * @param platformAdminOnly only users with the platform administrator role
 */
public record UserSearchCriteria(
    Optional<String> text,
    Optional<UserStatus> status,
    boolean platformAdminOnly
) {

    public static final int MAX_TEXT_LENGTH = 100;

    public UserSearchCriteria {
        Objects.requireNonNull(text);
        Objects.requireNonNull(status);

        text = text.map(String::trim).filter(value -> !value.isEmpty());
        if (text.isPresent() && text.get().length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("Search text must be at most " + MAX_TEXT_LENGTH + " characters");
        }
    }

    public static UserSearchCriteria none() {
        return new UserSearchCriteria(Optional.empty(), Optional.empty(), false);
    }
}
