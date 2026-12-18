package com.aiplatform.middleware.domain.website;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Objects;

public record WebsiteUrl(String value) {

    private static final String HTTPS_SCHEME = "https";

    public WebsiteUrl {
        Objects.requireNonNull(value, "Website URL is required");

        String normalizedValue = value.trim();

        if (normalizedValue.isEmpty() || !isValid(normalizedValue)) {
            throw new IllegalArgumentException("Invalid URL");
        }

        value = normalizedValue.toLowerCase(Locale.ROOT);
    }

    private static boolean isValid(String value) {
        URI uri;

        try {
            uri = new URI(value);
        } catch (URISyntaxException e) {
            return false;
        }

        String path = uri.getRawPath();

        return HTTPS_SCHEME.equalsIgnoreCase(uri.getScheme())
            && uri.getHost() != null
            && uri.getRawUserInfo() == null
            && uri.getRawQuery() == null
            && uri.getRawFragment() == null
            && (path == null || path.isEmpty() || path.equals("/"));
    }
}
