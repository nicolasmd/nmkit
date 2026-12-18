package com.aiplatform.middleware.application.port.in.admin.audit.list;

import java.util.List;

import com.aiplatform.middleware.application.port.in.admin.audit.AuditEventView;

/** One page of audit events, newest first. */
public record ListAuditEventsResult(List<AuditEventView> items, int page, int size, long totalElements) {

    public ListAuditEventsResult {
        items = List.copyOf(items);
    }

    public int totalPages() {
        return (int) ((totalElements + size - 1) / size);
    }
}
