-- Platform administration: user suspension and audit log.

-- SUSPENDED: blocked by a platform administrator (INACTIVE stays for a closure by the owner)
ALTER TABLE users
    ADD CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'));

-- Few rows: the "at least one active administrator" check reads them all
CREATE INDEX ix_users_platform_role
    ON users (platform_role)
    WHERE platform_role IS NOT NULL;

-- Append-only. actor_id has no foreign key on purpose: the log must not
-- depend on the life of accounts. NULL actor: the system or an anonymous request.
CREATE TABLE audit_events (
    id UUID NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    actor_id UUID NULL,
    action VARCHAR(100) NOT NULL,
    target_type VARCHAR(50) NOT NULL,
    -- user, organization or onboarding email id; typed email or IP for LOGIN
    target_id VARCHAR(255) NOT NULL,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,

    CONSTRAINT pk_audit_events PRIMARY KEY (id),
    CONSTRAINT ck_audit_events_target_type
        CHECK (target_type IN ('USER', 'ORGANIZATION', 'ONBOARDING_EMAIL', 'LOGIN'))
);

CREATE INDEX ix_audit_events_occurred_at
    ON audit_events (occurred_at DESC, id DESC);

CREATE INDEX ix_audit_events_target
    ON audit_events (target_type, target_id, occurred_at DESC);

CREATE INDEX ix_audit_events_actor
    ON audit_events (actor_id, occurred_at DESC);

CREATE INDEX ix_audit_events_action
    ON audit_events (action, occurred_at DESC);
