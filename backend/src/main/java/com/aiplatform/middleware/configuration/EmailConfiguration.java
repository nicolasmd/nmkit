package com.aiplatform.middleware.configuration;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.support.TransactionTemplate;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.infrastructure.adapter.out.email.EmailSender;
import com.aiplatform.middleware.infrastructure.adapter.out.email.content.OwaspHtmlContentSanitizer;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxDispatcher;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxScheduler;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.JpaEmailOutboxAdapter;
import com.aiplatform.middleware.infrastructure.adapter.out.email.smtp.SmtpEmailSender;
import com.aiplatform.middleware.infrastructure.adapter.out.email.template.ThymeleafEmailRenderer;

/**
 * Email delivery: transactional outbox, Thymeleaf rendering, SMTP transport
 * and the scheduled dispatcher.
 */
@Configuration
@EnableScheduling
public class EmailConfiguration {

    private static final String EMAIL_TEMPLATES_PREFIX = "templates/email/";

    @Bean
    public EmailOutbox emailOutbox(EmailOutboxJpaRepository repository, Clock clock) {
        return new JpaEmailOutboxAdapter(repository, clock);
    }

    /**
     * Dedicated engine, separate from any web view resolution:
     * {@code *.txt} files are rendered in TEXT mode, {@code *.html} in HTML mode
     * (where {@code th:text} escapes parameters).
     */
    @Bean
    public TemplateEngine emailTemplateEngine() {
        TemplateEngine engine = new TemplateEngine();
        engine.addTemplateResolver(templateResolver(TemplateMode.TEXT, "*.txt", 1));
        engine.addTemplateResolver(templateResolver(TemplateMode.HTML, "*.html", 2));
        return engine;
    }

    /** Cleans the HTML written by platform administrators (onboarding emails), on save and on rendering. */
    @Bean
    public OwaspHtmlContentSanitizer htmlContentSanitizer() {
        return new OwaspHtmlContentSanitizer();
    }

    @Bean
    public ThymeleafEmailRenderer emailRenderer(
        TemplateEngine emailTemplateEngine,
        OwaspHtmlContentSanitizer htmlContentSanitizer,
        @Value("${app.frontend-url}") String frontendUrl,
        @Value("${app.public-api-url}") String publicApiUrl,
        @Value("${app.email.locale:fr}") Locale locale
    ) {
        return new ThymeleafEmailRenderer(emailTemplateEngine, htmlContentSanitizer, frontendUrl, publicApiUrl, locale);
    }

    @Bean
    public EmailSender emailSender(
        JavaMailSender javaMailSender,
        @Value("${app.email.from}") String from
    ) {
        return new SmtpEmailSender(javaMailSender, from);
    }

    @Bean
    public EmailOutboxDispatcher emailOutboxDispatcher(
        EmailOutboxJpaRepository repository,
        ThymeleafEmailRenderer emailRenderer,
        EmailSender emailSender,
        TransactionTemplate transactionTemplate,
        Clock clock,
        @Value("${app.email.outbox.max-attempts:5}") int maxAttempts,
        @Value("${app.email.outbox.initial-backoff:1m}") Duration initialBackoff,
        @Value("${app.email.outbox.batch-size:20}") int batchSize
    ) {
        return new EmailOutboxDispatcher(
            repository, emailRenderer, emailSender, transactionTemplate,
            clock, maxAttempts, initialBackoff, batchSize
        );
    }

    @Bean
    @ConditionalOnProperty(name = "app.email.outbox.dispatcher.enabled", havingValue = "true", matchIfMissing = true)
    public EmailOutboxScheduler emailOutboxScheduler(EmailOutboxDispatcher emailOutboxDispatcher) {
        return new EmailOutboxScheduler(emailOutboxDispatcher);
    }

    private static ClassLoaderTemplateResolver templateResolver(TemplateMode mode, String pattern, int order) {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix(EMAIL_TEMPLATES_PREFIX);
        resolver.setTemplateMode(mode);
        resolver.setResolvablePatterns(Set.of(pattern));
        resolver.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resolver.setCheckExistence(true);
        resolver.setOrder(order);
        return resolver;
    }
}
