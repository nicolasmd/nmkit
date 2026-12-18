package com.aiplatform.middleware.application.port.out.email;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import com.aiplatform.middleware.domain.user.Email;

/**
 * An email to send, independent of any rendering or transport:
 * a recipient, a template and the template's parameters.
 */
public record EmailMessage(Email to, EmailTemplate template, Map<String, String> params) {

    public EmailMessage {
        Objects.requireNonNull(to, "Recipient is required");
        Objects.requireNonNull(template, "Template is required");
        Objects.requireNonNull(params, "Params are required");

        // Map.copyOf rejects null keys and values, and makes the record immutable
        params = Map.copyOf(params);

        Set<String> missing = new TreeSet<>(template.requiredParams());
        missing.removeAll(params.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException(
                "Missing parameters for " + template + ": " + missing
            );
        }
    }
}
