package com.aiplatform.middleware.infrastructure.adapter.out.email.smtp;

import java.nio.charset.StandardCharsets;

import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import com.aiplatform.middleware.infrastructure.adapter.out.email.EmailSender;
import com.aiplatform.middleware.infrastructure.adapter.out.email.RenderedEmail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/**
 * Sends through any SMTP server (Mailpit locally, the provider's SMTP relay
 * in production), so no provider-specific SDK is needed.
 */
public class SmtpEmailSender implements EmailSender {

    static final String LIST_UNSUBSCRIBE = "List-Unsubscribe";
    static final String LIST_UNSUBSCRIBE_POST = "List-Unsubscribe-Post";

    private final JavaMailSender mailSender;
    private final String from;

    public SmtpEmailSender(JavaMailSender mailSender, String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public void send(RenderedEmail email) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(
                message, true, StandardCharsets.UTF_8.name()
            );
            helper.setFrom(from);
            helper.setTo(email.to());
            helper.setSubject(email.subject());
            helper.setText(email.textBody(), email.htmlBody());
            if (email.listUnsubscribeUrl() != null) {
                // RFC 2369 + RFC 8058: unsubscribe button in the mail client,
                // required by Gmail and Yahoo for bulk senders
                message.setHeader(LIST_UNSUBSCRIBE, "<" + email.listUnsubscribeUrl() + ">");
                message.setHeader(LIST_UNSUBSCRIBE_POST, "List-Unsubscribe=One-Click");
            }
        } catch (MessagingException e) {
            throw new MailPreparationException("Could not build the email", e);
        }
        mailSender.send(message);
    }
}
