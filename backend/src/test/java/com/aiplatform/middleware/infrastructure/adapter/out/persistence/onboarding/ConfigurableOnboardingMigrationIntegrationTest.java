package com.aiplatform.middleware.infrastructure.adapter.out.persistence.onboarding;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * V10__configurable_onboarding.sql on a database that already ran the
 * hard-coded sequence: the journal is carried over to every variant, and the
 * old-template emails still pending are dropped (and will be queued again).
 * No Spring context: Flyway is driven step by step.
 */
@Testcontainers
class ConfigurableOnboardingMigrationIntegrationTest {

    private static final String DAY_1_WITHOUT_ORGANIZATION = "7d3e0b52-1a01-4c00-9a00-000000000101";
    private static final String DAY_1_WITH_ORGANIZATION = "7d3e0b52-1a01-4c00-9a00-000000000102";
    private static final String DAY_3_WITHOUT_ORGANIZATION = "7d3e0b52-1a01-4c00-9a00-000000000301";
    private static final String DAY_3_ORGANIZATION_WITHOUT_TEAM = "7d3e0b52-1a01-4c00-9a00-000000000302";
    private static final String DAY_7 = "7d3e0b52-1a01-4c00-9a00-000000000701";

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Test
    void shouldCarryTheJournalOverToEveryVariantAndDropPendingOldEmails() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
            postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()
        );
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        migrateTo(dataSource, "9");

        // Alice got day 1 and day 3 (skipped); Bob got day 7; Carol's day 1 is still in the outbox
        UUID alice = insertUser(jdbc, "alice@acme.com");
        UUID bob = insertUser(jdbc, "bob@acme.com");
        UUID carol = insertUser(jdbc, "carol@acme.com");
        log(jdbc, alice, "DAY_1", "SENT");
        log(jdbc, alice, "DAY_3", "SKIPPED");
        log(jdbc, bob, "DAY_7", "SENT");
        log(jdbc, carol, "DAY_1", "SENT");
        outbox(jdbc, "alice@acme.com", "ONBOARDING_DAY_1", "SENT");
        outbox(jdbc, "carol@acme.com", "ONBOARDING_DAY_1", "PENDING");
        outbox(jdbc, "carol@acme.com", "EMAIL_VERIFICATION", "PENDING");

        migrateTo(dataSource, "10");

        assertThat(journal(jdbc, alice)).containsExactlyInAnyOrder(
            DAY_1_WITHOUT_ORGANIZATION + ":SENT",
            DAY_1_WITH_ORGANIZATION + ":SENT",
            DAY_3_WITHOUT_ORGANIZATION + ":SKIPPED",
            DAY_3_ORGANIZATION_WITHOUT_TEAM + ":SKIPPED");
        assertThat(journal(jdbc, bob)).containsExactly(DAY_7 + ":SENT");
        // Pending old email dropped with its journal entry: the next run queues it again
        assertThat(journal(jdbc, carol)).isEmpty();
        assertThat(jdbc.queryForList(
            "SELECT recipient || ':' || template || ':' || status FROM email_outbox ORDER BY recipient, template",
            String.class))
            .containsExactly(
                "alice@acme.com:ONBOARDING_DAY_1:SENT",
                "carol@acme.com:EMAIL_VERIFICATION:PENDING");
        assertThat(jdbc.queryForObject(
            "SELECT count(*) FROM onboarding_emails WHERE status = 'ACTIVE'", Integer.class))
            .isEqualTo(5);
    }

    private static void migrateTo(DriverManagerDataSource dataSource, String version) {
        Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .target(version)
            .load()
            .migrate();
    }

    private static UUID insertUser(JdbcTemplate jdbc, String email) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO users (id, email, first_name, last_name, status, created_at, updated_at, email_verified_at)
            VALUES (?, ?, 'First', 'Last', 'ACTIVE', now(), now(), now())
            """, id, email);
        return id;
    }

    private static void log(JdbcTemplate jdbc, UUID userId, String step, String outcome) {
        jdbc.update(
            "INSERT INTO onboarding_email_log (user_id, step, outcome, created_at) VALUES (?, ?, ?, now())",
            userId, step, outcome
        );
    }

    private static void outbox(JdbcTemplate jdbc, String recipient, String template, String status) {
        jdbc.update("""
            INSERT INTO email_outbox (id, recipient, template, params, status, next_attempt_at, created_at)
            VALUES (?, ?, ?, '{}'::jsonb, ?, now(), now())
            """, UUID.randomUUID(), recipient, template, status);
    }

    private static List<String> journal(JdbcTemplate jdbc, UUID userId) {
        return jdbc.queryForList(
            "SELECT onboarding_email_id || ':' || outcome FROM onboarding_email_log WHERE user_id = ?",
            String.class,
            userId
        );
    }
}
