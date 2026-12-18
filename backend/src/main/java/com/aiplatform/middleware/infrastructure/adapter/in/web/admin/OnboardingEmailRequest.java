package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailContent;
import com.aiplatform.middleware.domain.onboarding.OnboardingAudience;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;

/** Same limits as the domain {@link OnboardingEmail}, so an accepted request does not fail later. */
@Schema(description = "Content and targeting of an onboarding email")
public record OnboardingEmailRequest(

    @Schema(description = "Internal label, shown to administrators only", example = "J+1 · Bienvenue (sans organisation)")
    @NotBlank
    @Size(max = OnboardingEmail.MAX_NAME_LENGTH)
    String name,

    @Schema(description = "Calendar days after the account creation (0 = on the day of signup)", example = "1")
    @NotNull
    @Min(0)
    @Max(OnboardingEmail.MAX_DELAY_DAYS)
    Integer delayDays,

    @Schema(description = """
        Users the email is meant for, judged on the day it is due: `ALL`; \
        `WITHOUT_ORGANIZATION` (no organization yet); `WITH_ORGANIZATION`; \
        `ORGANIZATION_WITHOUT_TEAM` (in an organization, but alone in each of them)""",
        example = "WITHOUT_ORGANIZATION")
    @NotNull
    OnboardingAudience audience,

    @Schema(description = "Subject line, one line; may hold {{firstName}}", example = "Bienvenue {{firstName}} !")
    @NotBlank
    @Size(max = OnboardingEmail.MAX_SUBJECT_LENGTH)
    String subject,

    @Schema(description = """
        Body in HTML, cleaned on save (whitelist): p, br, strong/b, em/i, u, \
        h2, h3, ul/ol/li, blockquote, hr; links (a href) in http(s), mailto or \
        starting with {{frontendUrl}}, with class="button" for a call-to-action \
        button; images (img src) in https with alt, width, height. Anything \
        else is removed (styles, scripts, other attributes). Variables: \
        {{firstName}}, {{frontendUrl}}.""",
        example = "<p>Bonjour {{firstName}},</p><p><a class=\"button\" href=\"{{frontendUrl}}\">Créer mon organisation</a></p>")
    @NotBlank
    @Size(max = OnboardingEmail.MAX_BODY_LENGTH)
    String bodyHtml

) {

    public OnboardingEmailContent toContent() {
        return new OnboardingEmailContent(name, delayDays, audience, subject, bodyHtml);
    }
}
