package com.aiplatform.middleware.domain.onboarding;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OnboardingAudienceTest {

    @ParameterizedTest(name = "{0}, organization={1}, team={2} -> {3}")
    @CsvSource({
        "ALL, false, false, true",
        "ALL, true, true, true",
        "WITHOUT_ORGANIZATION, false, false, true",
        "WITHOUT_ORGANIZATION, true, false, false",
        "WITH_ORGANIZATION, false, false, false",
        "WITH_ORGANIZATION, true, true, true",
        "ORGANIZATION_WITHOUT_TEAM, false, false, false",
        "ORGANIZATION_WITHOUT_TEAM, true, false, true",
        "ORGANIZATION_WITHOUT_TEAM, true, true, false"
    })
    void shouldMatchUsersOfTheAudience(OnboardingAudience audience, boolean hasOrganization, boolean hasTeam, boolean expected) {
        assertThat(audience.matches(hasOrganization, hasTeam)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"ALL, false", "WITHOUT_ORGANIZATION, false", "WITH_ORGANIZATION, false", "ORGANIZATION_WITHOUT_TEAM, true"})
    void shouldOnlyNeedTeamInformationWhenItMatters(OnboardingAudience audience, boolean expected) {
        assertThat(audience.needsTeamInformation()).isEqualTo(expected);
    }
}
