package com.aiplatform.middleware.domain.audit;

import java.util.Objects;
import java.util.UUID;

public record AuditEventId(UUID value) {

    public AuditEventId {
        Objects.requireNonNull(value, "Audit event id is required");
    }

    public static AuditEventId generate() {
        return new AuditEventId(UUID.randomUUID());
    }

    public static AuditEventId from(UUID value) {
        return new AuditEventId(value);
    }
}
