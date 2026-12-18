package com.aiplatform.middleware.application.port.out.onboarding;

/**
 * Whitelist cleaning of HTML written by a platform administrator: keeps the
 * text formatting and safe links, removes scripts, event handlers, styles
 * and anything else. The variables of {@code OnboardingPlaceholders} are
 * kept as they are, links starting with {@code {{frontendUrl}}} included.
 */
public interface HtmlContentSanitizer {

    String sanitize(String html);
}
