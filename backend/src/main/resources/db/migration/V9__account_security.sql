-- Failed login counters, per email (ACCOUNT) and per client IP (IP).
-- The email key is the address typed at login, whether an account exists or not.
CREATE TABLE login_attempts (
    key_type VARCHAR(20) NOT NULL,
    key_value VARCHAR(255) NOT NULL,
    failure_count INTEGER NOT NULL,
    window_started_at TIMESTAMP WITH TIME ZONE NULL,
    locked_until TIMESTAMP WITH TIME ZONE NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_login_attempts PRIMARY KEY (key_type, key_value),
    CONSTRAINT ck_login_attempts_key_type CHECK (key_type IN ('ACCOUNT', 'IP')),
    CONSTRAINT ck_login_attempts_failure_count CHECK (failure_count >= 0)
);

CREATE TABLE password_reset_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    -- SHA-256 of the raw token, hex encoded; the raw token is only in the email
    token_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    used_at TIMESTAMP WITH TIME ZONE NULL,

    CONSTRAINT uk_password_reset_tokens_hash UNIQUE (token_hash),

    CONSTRAINT fk_password_reset_tokens_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE CASCADE
);

CREATE INDEX ix_password_reset_tokens_user
    ON password_reset_tokens (user_id);

CREATE TABLE email_change_requests (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    new_email VARCHAR(255) NOT NULL,
    -- SHA-256 of the raw token, hex encoded; the raw token is only in the email
    token_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    used_at TIMESTAMP WITH TIME ZONE NULL,

    CONSTRAINT uk_email_change_requests_hash UNIQUE (token_hash),

    CONSTRAINT fk_email_change_requests_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE CASCADE
);

CREATE INDEX ix_email_change_requests_user
    ON email_change_requests (user_id);
