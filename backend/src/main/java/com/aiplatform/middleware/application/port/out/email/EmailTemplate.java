package com.aiplatform.middleware.application.port.out.email;

import java.util.HashSet;
import java.util.Set;

/**
 * Catalog of the emails the platform sends.
 *
 * <p>The application only picks a template and provides its parameters;
 * the wording, layout and links live in the infrastructure (one set of
 * template files per entry). Each entry declares the parameters it needs,
 * so a missing one is caught when the message is enqueued, not minutes
 * later when the dispatcher renders it.
 *
 * <p>{@link EmailCategory#MARKETING} templates always require
 * {@link #UNSUBSCRIBE_TOKEN_PARAM}: an unsubscribe link cannot be forgotten.
 */
public enum EmailTemplate {

    /** Sent at signup and on resend. Parameters: first name and raw verification token. */
    EMAIL_VERIFICATION(EmailCategory.TRANSACTIONAL, Set.of("firstName", "token")),

    /**
     * Invitation to join an organization. {@code role}: "ADMIN" or "MEMBER";
     * {@code token}: raw invitation token.
     */
    ORGANIZATION_INVITATION(EmailCategory.TRANSACTIONAL, Set.of("organizationName", "inviterName", "role", "token")),

    /** "Forgotten password" link. Parameters: first name and raw reset token. */
    PASSWORD_RESET(EmailCategory.TRANSACTIONAL, Set.of("firstName", "token")),

    /** Security notice after a password change or reset. */
    PASSWORD_CHANGED(EmailCategory.TRANSACTIONAL, Set.of("firstName")),

    /** Sent to the new address of an email change. {@code token}: raw confirmation token. */
    EMAIL_CHANGE_CONFIRMATION(EmailCategory.TRANSACTIONAL, Set.of("firstName", "newEmail", "token")),

    /**
     * Security notice sent to the previous address once an email change is
     * confirmed. {@code maskedNewEmail}: new address, partly hidden.
     */
    EMAIL_CHANGED(EmailCategory.TRANSACTIONAL, Set.of("firstName", "maskedNewEmail")),

    /** Notice: a platform administrator suspended the account (sent although suspended). */
    ACCOUNT_SUSPENDED(EmailCategory.TRANSACTIONAL, Set.of("firstName")),

    /** Notice: a platform administrator lifted the suspension. */
    ACCOUNT_REACTIVATED(EmailCategory.TRANSACTIONAL, Set.of("firstName")),

    /** Notice: the user became a platform administrator. */
    PLATFORM_ADMIN_GRANTED(EmailCategory.TRANSACTIONAL, Set.of("firstName")),

    /** Notice: the user is no longer a platform administrator. */
    PLATFORM_ADMIN_REVOKED(EmailCategory.TRANSACTIONAL, Set.of("firstName")),

    /**
     * Email of the onboarding sequence, written by a platform administrator.
     * {@code subject} and {@code bodyHtml} are the administrator's content
     * (already cleaned, may hold {@code {{firstName}}} and {@code {{frontendUrl}}}):
     * the renderer fills the variables, cleans the result again and frames it
     * in a fixed layout. Never processed as a template.
     */
    ONBOARDING(EmailCategory.MARKETING, Set.of("firstName", "subject", "bodyHtml"));

    /** Signed token of the unsubscribe link, required by every marketing template. */
    public static final String UNSUBSCRIBE_TOKEN_PARAM = "unsubscribeToken";

    private final EmailCategory category;
    private final Set<String> requiredParams;

    EmailTemplate(EmailCategory category, Set<String> params) {
        this.category = category;
        Set<String> required = new HashSet<>(params);
        if (category == EmailCategory.MARKETING) {
            required.add(UNSUBSCRIBE_TOKEN_PARAM);
        }
        this.requiredParams = Set.copyOf(required);
    }

    public EmailCategory category() {
        return category;
    }

    public Set<String> requiredParams() {
        return requiredParams;
    }
}
