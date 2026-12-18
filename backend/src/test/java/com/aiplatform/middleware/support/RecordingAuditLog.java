package com.aiplatform.middleware.support;

import java.util.ArrayList;
import java.util.List;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;

/** In-memory audit log for unit tests: keeps what was recorded, in order. */
public final class RecordingAuditLog implements AuditLog {

    private final List<AuditEvent> events = new ArrayList<>();

    @Override
    public void record(AuditEvent event) {
        events.add(event);
    }

    public List<AuditEvent> events() {
        return List.copyOf(events);
    }

    public List<AuditAction> actions() {
        return events.stream().map(AuditEvent::action).toList();
    }

    /** The only event recorded; fails if there is none or several. */
    public AuditEvent single() {
        if (events.size() != 1) {
            throw new AssertionError("Expected exactly one audit event, got " + actions());
        }
        return events.get(0);
    }
}
