package com.aiplatform.middleware.application.service.admin;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * What follows every effective user administration action: the audit event
 * and the email to the user. Both join the transaction of the action.
 */
public class AdminUserNotifier {

    private final AuditLog auditLog;
    private final EmailOutbox emailOutbox;

    public AdminUserNotifier(AuditLog auditLog, EmailOutbox emailOutbox) {
        this.auditLog = Objects.requireNonNull(auditLog);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
    }

    void changed(Instant now, UserId requesterId, User user, AuditAction action, EmailTemplate template) {
        auditLog.record(AuditEvent.record(
            now, requesterId, action, AuditTargetType.USER,
            user.getId().value().toString(),
            Map.of("email", user.getEmail().value())));

        emailOutbox.enqueue(new EmailMessage(
            user.getEmail(),
            template,
            Map.of("firstName", user.getFirstName())));
    }
}
