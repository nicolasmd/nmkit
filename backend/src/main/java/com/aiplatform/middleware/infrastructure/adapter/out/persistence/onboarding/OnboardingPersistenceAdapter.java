package com.aiplatform.middleware.infrastructure.adapter.out.persistence.onboarding;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;

import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailOutcome;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingRepository;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Plain SQL rather than JPA: a set-based selection over users and the journal,
 * and an insert that must not fail on a duplicate ({@code ON CONFLICT DO NOTHING}).
 * Runs in the caller's transaction (JpaTransactionManager shares its connection).
 */
public class OnboardingPersistenceAdapter implements OnboardingRepository {

    /** Smaller than any UUID: keyset start for the first page. */
    private static final UUID MIN_UUID = new UUID(0L, 0L);

    private final JdbcClient jdbcClient;

    public OnboardingPersistenceAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<UserId> findDueUserIds(
        OnboardingEmailId emailId,
        Instant createdFrom,
        Instant createdBefore,
        Optional<UserId> afterUserId,
        int limit
    ) {
        return jdbcClient.sql("""
                SELECT u.id FROM users u
                WHERE u.status = 'ACTIVE'
                  AND u.email_verified_at IS NOT NULL
                  AND u.marketing_emails_unsubscribed_at IS NULL
                  AND u.created_at >= :createdFrom
                  AND u.created_at < :createdBefore
                  AND u.id > :afterId
                  AND NOT EXISTS (
                      SELECT 1 FROM onboarding_email_log l
                      WHERE l.user_id = u.id AND l.onboarding_email_id = :emailId
                  )
                ORDER BY u.id
                LIMIT :limit
                """)
            .param("createdFrom", toTimestamp(createdFrom))
            .param("createdBefore", toTimestamp(createdBefore))
            .param("afterId", afterUserId.map(UserId::value).orElse(MIN_UUID))
            .param("emailId", emailId.value())
            .param("limit", limit)
            .query(UUID.class)
            .list()
            .stream()
            .map(UserId::from)
            .toList();
    }

    @Override
    public boolean recordIfAbsent(UserId userId, OnboardingEmailId emailId, OnboardingEmailOutcome outcome, Instant now) {
        int inserted = jdbcClient.sql("""
                INSERT INTO onboarding_email_log (user_id, onboarding_email_id, outcome, created_at)
                VALUES (:userId, :emailId, :outcome, :now)
                ON CONFLICT (user_id, onboarding_email_id) DO NOTHING
                """)
            .param("userId", userId.value())
            .param("emailId", emailId.value())
            .param("outcome", outcome.name())
            .param("now", toTimestamp(now))
            .update();
        return inserted == 1;
    }

    private static OffsetDateTime toTimestamp(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
