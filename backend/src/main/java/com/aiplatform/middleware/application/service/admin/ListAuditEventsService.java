package com.aiplatform.middleware.application.service.admin;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.aiplatform.middleware.application.port.in.admin.audit.AuditEventView;
import com.aiplatform.middleware.application.port.in.admin.audit.list.ListAuditEventsQuery;
import com.aiplatform.middleware.application.port.in.admin.audit.list.ListAuditEventsResult;
import com.aiplatform.middleware.application.port.in.admin.audit.list.ListAuditEventsUseCase;
import com.aiplatform.middleware.application.port.out.audit.AuditEventCriteria;
import com.aiplatform.middleware.application.port.out.audit.AuditEventRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Reads the audit log, newest first. Actor and target user emails are
 * resolved in one query for the whole page.
 * Platform administrators only (see {@link PlatformAccessPolicy}).
 */
public class ListAuditEventsService implements ListAuditEventsUseCase {

    private final AuditEventRepository auditEventRepository;
    private final UserRepository userRepository;
    private final PlatformAccessPolicy platformAccessPolicy;

    public ListAuditEventsService(
        AuditEventRepository auditEventRepository,
        UserRepository userRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        this.auditEventRepository = Objects.requireNonNull(auditEventRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
    }

    @Override
    public ListAuditEventsResult execute(ListAuditEventsQuery query) {
        platformAccessPolicy.requirePlatformAdmin(query.requesterId());

        AuditEventCriteria criteria = new AuditEventCriteria(
            query.actorId(), query.targetType(), query.targetId(),
            query.action(), query.from(), query.to());
        List<AuditEvent> events = auditEventRepository.findPage(criteria, query.page(), query.size());

        Map<UserId, String> emails = emailsOf(events);
        List<AuditEventView> items = events.stream()
            .map(event -> new AuditEventView(
                event.id().value(),
                event.occurredAt(),
                event.action(),
                event.actorId().map(UserId::value).orElse(null),
                event.actorId().map(emails::get).orElse(null),
                event.targetType(),
                event.targetId(),
                targetUserId(event).map(emails::get).orElse(null),
                event.details()))
            .toList();

        return new ListAuditEventsResult(items, query.page(), query.size(), auditEventRepository.count(criteria));
    }

    private Map<UserId, String> emailsOf(List<AuditEvent> events) {
        Set<UserId> ids = new HashSet<>();
        for (AuditEvent event : events) {
            event.actorId().ifPresent(ids::add);
            targetUserId(event).ifPresent(ids::add);
        }
        return userRepository.findAllByIds(List.copyOf(ids)).stream()
            .collect(Collectors.toMap(User::getId, user -> user.getEmail().value(), (a, b) -> a));
    }

    private static Optional<UserId> targetUserId(AuditEvent event) {
        if (event.targetType() != AuditTargetType.USER) {
            return Optional.empty();
        }
        try {
            return Optional.of(UserId.from(UUID.fromString(event.targetId())));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
