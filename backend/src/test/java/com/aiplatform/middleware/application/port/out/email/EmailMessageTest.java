package com.aiplatform.middleware.application.port.out.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.user.Email;

class EmailMessageTest {

    private static final Email TO = new Email("john@acme.com");

    @Test
    void shouldAcceptMessageWithAllRequiredParams() {
        EmailMessage message = new EmailMessage(
            TO, EmailTemplate.EMAIL_VERIFICATION, Map.of("firstName", "John", "token", "abc")
        );

        assertThat(message.params()).containsEntry("token", "abc");
    }

    @Test
    void shouldRejectMissingRequiredParams() {
        assertThatThrownBy(() -> new EmailMessage(
            TO, EmailTemplate.EMAIL_VERIFICATION, Map.of("firstName", "John", "subject", "Hi", "bodyHtml", "<p>Hi</p>")
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("token");
    }

    @Test
    void shouldRejectNullParamValue() {
        Map<String, String> params = new HashMap<>();
        params.put("firstName", "John");
        params.put("token", null);

        assertThatThrownBy(() -> new EmailMessage(TO, EmailTemplate.EMAIL_VERIFICATION, params))
            .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldCopyParamsDefensively() {
        Map<String, String> params = new HashMap<>(Map.of("firstName", "John", "token", "abc"));
        EmailMessage message = new EmailMessage(TO, EmailTemplate.EMAIL_VERIFICATION, params);

        params.put("token", "changed");

        assertThat(message.params()).containsEntry("token", "abc");
        assertThatThrownBy(() -> message.params().put("x", "y"))
            .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldRequireRecipientAndTemplate() {
        assertThatThrownBy(() -> new EmailMessage(null, EmailTemplate.EMAIL_VERIFICATION, Map.of()))
            .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EmailMessage(TO, null, Map.of()))
            .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRequireUnsubscribeTokenForMarketingTemplates() {
        assertThat(EmailTemplate.ONBOARDING.category()).isEqualTo(EmailCategory.MARKETING);
        assertThat(EmailTemplate.ONBOARDING.requiredParams()).contains(EmailTemplate.UNSUBSCRIBE_TOKEN_PARAM);

        assertThatThrownBy(() -> new EmailMessage(
            TO, EmailTemplate.ONBOARDING, Map.of("firstName", "John", "subject", "Hi", "bodyHtml", "<p>Hi</p>")
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining(EmailTemplate.UNSUBSCRIBE_TOKEN_PARAM);
    }

    @Test
    void shouldNotRequireUnsubscribeTokenForTransactionalTemplates() {
        assertThat(EmailTemplate.EMAIL_VERIFICATION.category()).isEqualTo(EmailCategory.TRANSACTIONAL);
        assertThat(EmailTemplate.EMAIL_VERIFICATION.requiredParams())
            .doesNotContain(EmailTemplate.UNSUBSCRIBE_TOKEN_PARAM);
    }
}
