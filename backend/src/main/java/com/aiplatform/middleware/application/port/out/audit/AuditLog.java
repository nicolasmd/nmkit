package com.aiplatform.middleware.application.port.out.audit;

import com.aiplatform.middleware.domain.audit.AuditEvent;

/**
 * Appends to the audit log. Called inside the transaction of the action, so
 * the event is written if and only if the action is.
 */
public interface AuditLog {

    void record(AuditEvent event);
}
