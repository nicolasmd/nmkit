package com.aiplatform.middleware.infrastructure.adapter.out.email.template;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

import java.util.function.Function;

import org.springframework.web.util.HtmlUtils;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import com.aiplatform.middleware.application.port.out.email.EmailCategory;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.domain.onboarding.OnboardingPlaceholders;
import com.aiplatform.middleware.infrastructure.adapter.out.email.RenderedEmail;
import com.aiplatform.middleware.infrastructure.adapter.out.email.content.OwaspHtmlContentSanitizer;

/**
 * Renders an outbox entry with the files in {@code templates/email/}.
 * Each {@link EmailTemplate} has three files, named after the enum in
 * kebab case (EMAIL_VERIFICATION → {@code email-verification}):
 * <ul>
 *   <li>{@code <name>.subject.txt}: the subject line;</li>
 *   <li>{@code <name>.html}: the HTML body;</li>
 *   <li>{@code <name>.txt}: the plain-text body.</li>
 * </ul>
 * Templates see the message parameters as variables, plus {@code frontendUrl}
 * to build links: the application never deals with URLs.
 *
 * <p>Marketing templates also get {@code unsubscribeUrl} (frontend page that
 * confirms the opt-out), and the rendered email carries the backend one-click
 * URL for the {@code List-Unsubscribe} headers.
 *
 * <p>{@link EmailTemplate#ONBOARDING} carries content written by a platform
 * administrator. It is never processed by Thymeleaf (an injected expression
 * could run code on the server): its variables are filled in here, the result
 * is cleaned again, then handed to the fixed {@code onboarding.*} layout as
 * plain values ({@code onboardingSubject}, {@code onboardingHtml},
 * {@code onboardingText}).
 */
public class ThymeleafEmailRenderer {

    static final String FRONTEND_URL_VARIABLE = "frontendUrl";
    static final String UNSUBSCRIBE_URL_VARIABLE = "unsubscribeUrl";
    static final String UNSUBSCRIBE_PAGE_PATH = "/unsubscribe?token=";
    /** Must match the public endpoint of the web adapter. */
    static final String ONE_CLICK_UNSUBSCRIBE_PATH = "/api/public/email/unsubscribe?token=";

    static final String ONBOARDING_SUBJECT_VARIABLE = "onboardingSubject";
    static final String ONBOARDING_HTML_VARIABLE = "onboardingHtml";
    static final String ONBOARDING_TEXT_VARIABLE = "onboardingText";

    private final ITemplateEngine templateEngine;
    private final OwaspHtmlContentSanitizer sanitizer;
    private final String frontendUrl;
    private final String publicApiUrl;
    private final Locale locale;

    public ThymeleafEmailRenderer(
        ITemplateEngine templateEngine,
        OwaspHtmlContentSanitizer sanitizer,
        String frontendUrl,
        String publicApiUrl,
        Locale locale
    ) {
        this.templateEngine = templateEngine;
        this.sanitizer = sanitizer;
        this.frontendUrl = stripTrailingSlash(frontendUrl);
        this.publicApiUrl = stripTrailingSlash(publicApiUrl);
        this.locale = locale;
    }

    public RenderedEmail render(String recipient, String templateName, Map<String, String> params) {
        EmailTemplate template = EmailTemplate.valueOf(templateName);
        String baseName = template.name().toLowerCase(Locale.ROOT).replace('_', '-');

        Context context = new Context(locale);
        params.forEach(context::setVariable);
        context.setVariable(FRONTEND_URL_VARIABLE, frontendUrl);

        String listUnsubscribeUrl = null;
        if (template.category() == EmailCategory.MARKETING) {
            String token = encode(params.get(EmailTemplate.UNSUBSCRIBE_TOKEN_PARAM));
            context.setVariable(UNSUBSCRIBE_URL_VARIABLE, frontendUrl + UNSUBSCRIBE_PAGE_PATH + token);
            listUnsubscribeUrl = publicApiUrl + ONE_CLICK_UNSUBSCRIBE_PATH + token;
        }

        if (template == EmailTemplate.ONBOARDING) {
            addOnboardingContent(context, params);
        }

        String subject = templateEngine.process(baseName + ".subject.txt", context).strip();

        return new RenderedEmail(
            recipient,
            subject,
            templateEngine.process(baseName + ".html", context),
            templateEngine.process(baseName + ".txt", context),
            listUnsubscribeUrl
        );
    }

    private void addOnboardingContent(Context context, Map<String, String> params) {
        String firstName = params.getOrDefault(OnboardingPlaceholders.FIRST_NAME, "");
        Function<String, String> rawValue = name -> switch (name) {
            case OnboardingPlaceholders.FIRST_NAME -> firstName;
            case OnboardingPlaceholders.FRONTEND_URL -> frontendUrl;
            default -> "";
        };

        // Subject: plain text in a header, on one line
        String subject = OnboardingPlaceholders.replace(params.getOrDefault("subject", ""), rawValue)
            .replaceAll("[\\r\\n]+", " ")
            .strip();
        // Body: values escaped before insertion, then the whole is cleaned again
        String filled = OnboardingPlaceholders.replace(
            params.getOrDefault("bodyHtml", ""),
            name -> HtmlUtils.htmlEscape(rawValue.apply(name))
        );

        context.setVariable(ONBOARDING_SUBJECT_VARIABLE, subject);
        context.setVariable(ONBOARDING_HTML_VARIABLE, sanitizer.toEmailHtml(filled));
        context.setVariable(ONBOARDING_TEXT_VARIABLE, sanitizer.toPlainText(filled));
    }

    private static String encode(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Marketing email without " + EmailTemplate.UNSUBSCRIBE_TOKEN_PARAM);
        }
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
