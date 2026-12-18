package com.aiplatform.middleware.application.port.in.admin.organization.list;

import java.util.Objects;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param requesterId platform administrator asking for the list
 * @param page        zero-based page index
 * @param size        page size, between 1 and {@value #MAX_SIZE}
 */
public record ListOrganizationsQuery(UserId requesterId, int page, int size) {

    public static final int MAX_SIZE = 100;

    public ListOrganizationsQuery {
        Objects.requireNonNull(requesterId, "Requester id is required");

        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or positive");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_SIZE);
        }
    }
}
