package com.aiplatform.middleware.domain.onboarding;

/**
 * Who an onboarding email is meant for, judged on the day it is due.
 * A user outside the audience is skipped for that email, for good.
 *
 * <p>"Team": an organization the user belongs to (active membership) with at
 * least two active members.
 */
public enum OnboardingAudience {

    /** Every eligible user. */
    ALL,
    /** Users who belong to no organization yet. */
    WITHOUT_ORGANIZATION,
    /** Users who belong to at least one organization. */
    WITH_ORGANIZATION,
    /** Users who belong to an organization, but alone in each of them. */
    ORGANIZATION_WITHOUT_TEAM;

    public boolean matches(boolean hasOrganization, boolean hasTeam) {
        return switch (this) {
            case ALL -> true;
            case WITHOUT_ORGANIZATION -> !hasOrganization;
            case WITH_ORGANIZATION -> hasOrganization;
            case ORGANIZATION_WITHOUT_TEAM -> hasOrganization && !hasTeam;
        };
    }

    /** Whether {@link #matches} looks at {@code hasTeam} (costs one count per organization). */
    public boolean needsTeamInformation() {
        return this == ORGANIZATION_WITHOUT_TEAM;
    }
}
