package com.aiplatform.middleware.application.port.in.admin.organization.list;

import java.util.List;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

/**
 * One page of organizations.
 *
 * @param items         organizations of the page, newest first
 * @param page          zero-based page index
 * @param size          requested page size
 * @param totalElements number of organizations on the platform
 */
public record ListOrganizationsResult(
    List<OrganizationView> items,
    int page,
    int size,
    long totalElements
) {
    public ListOrganizationsResult {
        items = List.copyOf(items);
    }

    public int totalPages() {
        return (int) ((totalElements + size - 1) / size);
    }
}
