package com.aiplatform.middleware.application.service.onboarding;

import java.util.Map;
import java.util.Objects;

import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.UnsubscribeTokenSigner;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.user.User;

/**
 * Builds the outbox message of an onboarding email for a recipient. The
 * content is copied into the message: editing the email afterwards does not
 * change an email already queued.
 */
public class OnboardingEmailMessages {

    private final UnsubscribeTokenSigner unsubscribeTokenSigner;

    public OnboardingEmailMessages(UnsubscribeTokenSigner unsubscribeTokenSigner) {
        this.unsubscribeTokenSigner = Objects.requireNonNull(unsubscribeTokenSigner);
    }

    public EmailMessage to(User recipient, OnboardingEmail email) {
        return new EmailMessage(
            recipient.getEmail(),
            EmailTemplate.ONBOARDING,
            Map.of(
                "firstName", recipient.getFirstName(),
                "subject", email.getSubject(),
                "bodyHtml", email.getBodyHtml(),
                EmailTemplate.UNSUBSCRIBE_TOKEN_PARAM, unsubscribeTokenSigner.sign(recipient.getId())
            )
        );
    }
}
