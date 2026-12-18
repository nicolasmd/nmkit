package com.aiplatform.middleware.domain.onboarding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class OnboardingPlaceholdersTest {

    @Test
    void shouldReplaceKnownVariablesOnly() {
        String result = OnboardingPlaceholders.replace(
            "Hi {{firstName}}, {{ frontendUrl }}/x {{other}} ${firstName} $1 \\",
            name -> name.equals("firstName") ? "Jo$1" : "https://app"
        );

        assertThat(result).isEqualTo("Hi Jo$1, https://app/x {{other}} ${firstName} $1 \\");
    }

    @Test
    void shouldListEveryUnknownVariable() {
        assertThatThrownBy(() -> OnboardingPlaceholders.requireKnown("{{b}} {{a}} {{firstName}} {{a}}", "body"))
            .isInstanceOf(InvalidOnboardingEmailException.class)
            .hasMessage("Unknown variable(s) in body: {{a}}, {{b}}. Allowed: {{firstName}}, {{frontendUrl}}");
    }

    @Test
    void shouldAcceptTextWithoutVariables() {
        assertThatCode(() -> OnboardingPlaceholders.requireKnown("Plain { text } {single}", "body"))
            .doesNotThrowAnyException();
    }
}
