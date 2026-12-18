-- Transactional outbox for emails: rows are written in the same transaction
-- as the business change, then delivered by EmailOutboxDispatcher.
CREATE TABLE email_outbox (
    id UUID PRIMARY KEY,
    recipient VARCHAR(320) NOT NULL,
    template VARCHAR(100) NOT NULL,
    -- Emptied once the email is sent: it may hold one-time secrets (tokens)
    params JSONB NOT NULL,
    status VARCHAR(20) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_error VARCHAR(1000) NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    sent_at TIMESTAMP WITH TIME ZONE NULL,

    CONSTRAINT ck_email_outbox_status
        CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
);

-- The dispatcher only scans due PENDING rows
CREATE INDEX ix_email_outbox_pending
    ON email_outbox (next_attempt_at)
    WHERE status = 'PENDING';
