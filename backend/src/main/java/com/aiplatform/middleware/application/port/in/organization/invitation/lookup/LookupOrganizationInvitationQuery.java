package com.aiplatform.middleware.application.port.in.organization.invitation.lookup;

import java.util.Objects;

/**
 * @param token raw token received in the invitation email
 */
public record LookupOrganizationInvitationQuery(String token) {

    public LookupOrganizationInvitationQuery {
        Objects.requireNonNull(token);
    }

    /** Never logs the token: it grants access to the invitation. */
    @Override
    public String toString() {
        return "LookupOrganizationInvitationQuery[token=***]";
    }
}
