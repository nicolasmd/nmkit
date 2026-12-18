-- Opt-out of marketing emails (onboarding sequence...). NULL = receives them.
ALTER TABLE users ADD COLUMN marketing_emails_unsubscribed_at TIMESTAMP WITH TIME ZONE NULL;

-- The daily onboarding run selects users by creation date
CREATE INDEX ix_users_created_at ON users (created_at);

-- One row per user and step: the primary key guarantees a step is handled once,
-- even when several instances run the job at the same time.
CREATE TABLE onboarding_email_log (
    user_id UUID NOT NULL,
    step VARCHAR(20) NOT NULL,
    outcome VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_onboarding_email_log PRIMARY KEY (user_id, step),
    CONSTRAINT ck_onboarding_email_log_outcome CHECK (outcome IN ('SENT', 'SKIPPED')),
    CONSTRAINT fk_onboarding_email_log_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
