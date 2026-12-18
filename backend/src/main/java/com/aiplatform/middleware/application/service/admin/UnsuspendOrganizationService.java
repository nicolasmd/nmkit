package com.aiplatform.middleware.application.service.admin;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.organization.unsuspend.UnsuspendOrganizationCommand;
import com.aiplatform.middleware.application.port.in.admin.organization.unsuspend.UnsuspendOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;

/**
 * Lifts a suspension; the organization becomes ACTIVE. Not suspended: nothing is written.
 * Platform administrators only (see {@link PlatformAccessPolicy}).
 */
public class UnsuspendOrganizationService implements UnsuspendOrganizationUseCase {

    private final OrganizationRepository organizationRepository;
    private final PlatformAccessPolicy platformAccessPolicy;
    private final Clock clock;
    private final AuditLog auditLog;

    public UnsuspendOrganizationService(
        OrganizationRepository organizationRepository,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
        this.clock = Objects.requireNonNull(clock);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    @Override
    public OrganizationView execute(UnsuspendOrganizationCommand command) {
        platformAccessPolicy.requirePlatformAdmin(command.requesterId());

        OrganizationId organizationId = command.organizationId();
        Organization organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new OrganizationNotFoundException(organizationId));

        Instant now = clock.instant();
        if (organization.unsuspend(now)) {
            organizationRepository.save(organization);
            auditLog.record(AuditEvent.record(
                now, command.requesterId(), AuditAction.ORGANIZATION_UNSUSPENDED, AuditTargetType.ORGANIZATION,
                organizationId.value().toString(), Map.of("name", organization.getName())));
        }

        return OrganizationView.from(organization);
    }
}
