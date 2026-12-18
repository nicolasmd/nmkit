package com.aiplatform.middleware.application.port.out.audit;

import java.util.List;

import com.aiplatform.middleware.domain.audit.AuditEvent;

/** Reads the audit log. */
public interface AuditEventRepository {

    /**
     * One page of matching events, newest first (id as tie-breaker).
     *
     * @param page zero-based page index
     */
    List<AuditEvent> findPage(AuditEventCriteria criteria, int page, int size);

    long count(AuditEventCriteria criteria);
}
