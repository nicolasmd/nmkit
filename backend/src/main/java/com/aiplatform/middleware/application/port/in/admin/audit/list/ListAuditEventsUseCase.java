package com.aiplatform.middleware.application.port.in.admin.audit.list;

/** Reads the audit log (platform administrators only). */
public interface ListAuditEventsUseCase {

    ListAuditEventsResult execute(ListAuditEventsQuery query);
}
