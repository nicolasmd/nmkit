package com.aiplatform.middleware.application.service.admin;

import java.time.Instant;
import java.util.Map;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.user.UserId;

/** Same details for every onboarding email event: what the email looks like after the action. */
final class OnboardingEmailAudit {

    private OnboardingEmailAudit() {
    }

    static void record(AuditLog auditLog, Instant now, UserId actorId, AuditAction action, OnboardingEmail email) {
        auditLog.record(AuditEvent.record(
            now, actorId, action, AuditTargetType.ONBOARDING_EMAIL,
            email.getId().value().toString(),
            Map.of(
                "name", email.getName(),
                "delayDays", Integer.toString(email.getDelayDays()),
                "audience", email.getAudience().name(),
                "status", email.getStatus().name())));
    }
}
