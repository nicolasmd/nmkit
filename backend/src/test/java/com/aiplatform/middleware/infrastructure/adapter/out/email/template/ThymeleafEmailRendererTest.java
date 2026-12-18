package com.aiplatform.middleware.infrastructure.adapter.out.email.template;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.configuration.EmailConfiguration;
import com.aiplatform.middleware.infrastructure.adapter.out.email.RenderedEmail;
import com.aiplatform.middleware.infrastructure.adapter.out.email.content.OwaspHtmlContentSanitizer;

/** Uses the real template files and the engine configured for production. */
class ThymeleafEmailRendererTest {

    private final ThymeleafEmailRenderer renderer = new ThymeleafEmailRenderer(
        new EmailConfiguration().emailTemplateEngine(),
        new OwaspHtmlContentSanitizer(),
        "https://app.example.com/",
        "https://api.example.com/",
        Locale.FRENCH
    );

    @Test
    void shouldRenderEmailVerification() {
        RenderedEmail email = renderer.render(
            "john@acme.com",
            "EMAIL_VERIFICATION",
            Map.of("firstName", "John", "token", "tok-123")
        );

        assertThat(email.to()).isEqualTo("john@acme.com");
        assertThat(email.subject()).isEqualTo("Confirmez votre adresse email");
        // Trailing slash of the frontend URL is removed
        assertThat(email.htmlBody())
            .contains("href=\"https://app.example.com/verify-email?token=tok-123\"")
            .contains("Bonjour <span>John</span>");
        assertThat(email.textBody())
            .contains("Bonjour John,")
            .contains("https://app.example.com/verify-email?token=tok-123");
        // Transactional: no unsubscribe header
        assertThat(email.listUnsubscribe()).isEmpty();
    }

    @Test
    void shouldAddUnsubscribeLinksToMarketingEmails() {
        RenderedEmail email = renderer.render(
            "john@acme.com",
            "ONBOARDING",
            onboarding("John", "Hello", "<p>Hi</p>", "abc.def")
        );

        assertThat(email.htmlBody())
            .contains("href=\"https://app.example.com/unsubscribe?token=abc.def\"");
        assertThat(email.textBody())
            .contains("https://app.example.com/unsubscribe?token=abc.def");
        // One-click URL points to the API, not to the frontend
        assertThat(email.listUnsubscribe())
            .contains("https://api.example.com/api/public/email/unsubscribe?token=abc.def");
    }

    // ---------- Onboarding: content written by an administrator ----------

    @Test
    void shouldFillVariablesAndFrameTheAdministratorContent() {
        RenderedEmail email = renderer.render(
            "john@acme.com",
            "ONBOARDING",
            onboarding(
                "John",
                "Bienvenue {{firstName}} !",
                "<p>Bonjour {{ firstName }},</p><p><a class=\"button\" href=\"{{frontendUrl}}/organizations\">Créer</a></p>",
                "t.s"
            )
        );

        assertThat(email.subject()).isEqualTo("Bienvenue John !");
        assertThat(email.htmlBody())
            .contains("Bonjour John,")
            .contains("href=\"https://app.example.com/organizations\"")
            // Inline styles come from the renderer: the button and the paragraphs
            .contains("display:inline-block;background:#2563eb")
            .contains("<p style=\"font-size:16px")
            .doesNotContain("class=")
            // Fixed layout around the content
            .contains("href=\"https://app.example.com/unsubscribe?token=t.s\"");
        assertThat(email.textBody())
            .contains("Bonjour John,")
            .contains("Créer (https://app.example.com/organizations)")
            .contains("Ne plus recevoir ces emails : https://app.example.com/unsubscribe?token=t.s")
            .doesNotContain("<p>");
    }

    @Test
    void shouldEscapeTheFirstNameInsertedInTheAdministratorContent() {
        RenderedEmail email = renderer.render(
            "john@acme.com",
            "ONBOARDING",
            onboarding("<b>Jo</b>\r\nBcc: x@evil.com", "Hi {{firstName}}", "<p>Hi {{firstName}}</p>", "t.s")
        );

        assertThat(email.htmlBody())
            .doesNotContain("<b>Jo</b>")
            .contains("&lt;b&gt;Jo&lt;/b&gt;");
        // No header injection through the subject
        assertThat(email.subject()).doesNotContain("\n").doesNotContain("\r");
    }

    @Test
    void shouldNeverEvaluateTemplateExpressionsWrittenByTheAdministrator() {
        RenderedEmail email = renderer.render(
            "john@acme.com",
            "ONBOARDING",
            onboarding(
                "John",
                "[[${T(java.lang.System).getProperty('user.home')}]]",
                "<p>${T(java.lang.System).getProperty('user.home')} [[${frontendUrl}]] [(${unsubscribeUrl})]</p>",
                "t.s"
            )
        );

        String home = System.getProperty("user.home");
        assertThat(email.subject()).isEqualTo("[[${T(java.lang.System).getProperty('user.home')}]]");
        assertThat(email.htmlBody())
            .contains("${T(java.lang.System).getProperty")
            .doesNotContain(home);
        assertThat(email.textBody())
            .contains("[[${frontendUrl}]] [(${unsubscribeUrl})]")
            .doesNotContain(home);
    }

    @Test
    void shouldCleanTheAdministratorContentAgainOnRendering() {
        // Content altered in the database or in the outbox after the cleaning on save
        RenderedEmail email = renderer.render(
            "john@acme.com",
            "ONBOARDING",
            onboarding("John", "Hi", "<p onclick=\"steal()\">Hi</p><script>alert(1)</script>", "t.s")
        );

        assertThat(email.htmlBody())
            .doesNotContain("<script")
            .doesNotContain("onclick")
            .contains(">Hi</p>");
    }

    @Test
    void shouldEscapeParamsInHtmlBody() {
        RenderedEmail email = renderer.render(
            "john@acme.com",
            "EMAIL_VERIFICATION",
            Map.of("firstName", "<script>alert(1)</script>", "token", "tok")
        );

        assertThat(email.htmlBody())
            .doesNotContain("<script>")
            .contains("&lt;script&gt;");
    }

    /** Every catalog entry must have its three files and render with its required params. */
    @ParameterizedTest
    @EnumSource(EmailTemplate.class)
    void shouldHaveTemplateFilesForEveryCatalogEntry(EmailTemplate template) {
        Map<String, String> params = template.requiredParams().stream()
            .collect(java.util.stream.Collectors.toMap(name -> name, name -> "value-" + name));

        RenderedEmail email = renderer.render("john@acme.com", template.name(), params);

        assertThat(email.subject()).isNotBlank().doesNotContain("\n");
        assertThat(email.htmlBody()).isNotBlank();
        assertThat(email.textBody()).isNotBlank();
    }

    private static Map<String, String> onboarding(String firstName, String subject, String bodyHtml, String token) {
        return Map.of("firstName", firstName, "subject", subject, "bodyHtml", bodyHtml, "unsubscribeToken", token);
    }

    @Test
    void shouldRejectUnknownTemplate() {
        assertThatThrownBy(() -> renderer.render("john@acme.com", "UNKNOWN", Map.of()))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(Arrays.stream(EmailTemplate.values()).map(Enum::name)).doesNotContain("UNKNOWN");
    }
}
