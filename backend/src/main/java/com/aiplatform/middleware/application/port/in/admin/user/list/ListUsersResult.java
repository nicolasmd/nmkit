package com.aiplatform.middleware.application.port.in.admin.user.list;

import java.util.List;

import com.aiplatform.middleware.application.port.in.admin.user.UserSummaryView;

/**
 * One page of users.
 *
 * @param items         users of the page, newest first
 * @param totalElements number of users matching the filters
 */
public record ListUsersResult(List<UserSummaryView> items, int page, int size, long totalElements) {

    public ListUsersResult {
        items = List.copyOf(items);
    }

    public int totalPages() {
        return (int) ((totalElements + size - 1) / size);
    }
}
