CREATE TABLE organization_invitations (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    -- Normalized (trimmed, lower case) like users.email
    email VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    -- SHA-256 of the raw token, hex encoded; the raw token is only in the email
    token_hash VARCHAR(64) NOT NULL,
    invited_by UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    accepted_by UUID NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT uk_organization_invitations_token_hash UNIQUE (token_hash),

    CONSTRAINT ck_organization_invitations_status
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REVOKED')),

    CONSTRAINT ck_organization_invitations_accepted_by
        CHECK ((status = 'ACCEPTED') = (accepted_by IS NOT NULL)),

    CONSTRAINT fk_organization_invitations_organization
        FOREIGN KEY (organization_id)
        REFERENCES organizations (id)
        ON DELETE CASCADE,

    CONSTRAINT fk_organization_invitations_invited_by
        FOREIGN KEY (invited_by)
        REFERENCES users (id),

    CONSTRAINT fk_organization_invitations_accepted_by
        FOREIGN KEY (accepted_by)
        REFERENCES users (id)
);

-- At most one pending invitation per address and organization:
-- inviting again revokes the previous one first
CREATE UNIQUE INDEX uk_organization_invitations_pending_email
    ON organization_invitations (organization_id, email)
    WHERE status = 'PENDING';
