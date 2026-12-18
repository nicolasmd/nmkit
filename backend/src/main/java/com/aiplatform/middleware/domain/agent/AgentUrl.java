package com.aiplatform.middleware.domain.agent;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Objects;

public record AgentUrl(String value) {

    private static final String HTTPS_SCHEME = "https";

    public AgentUrl {
        Objects.requireNonNull(value, "Agent URL is required");

        URI uri = parse(value.trim());

        if (uri == null || !isValid(uri)) {
            throw new IllegalArgumentException("Invalid URL");
        }

        value = normalize(uri);
    }

    private static URI parse(String value) {
        if (value.isEmpty()) {
            return null;
        }

        try {
            return new URI(value);
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private static boolean isValid(URI uri) {
        return HTTPS_SCHEME.equalsIgnoreCase(uri.getScheme())
            && uri.getHost() != null
            && uri.getRawUserInfo() == null
            && uri.getRawQuery() == null
            && uri.getRawFragment() == null;
    }

    // Only the scheme and the host are case-insensitive:
    // the path is kept as is.
    private static String normalize(URI uri) {
        String port = uri.getPort() == -1 ? "" : ":" + uri.getPort();
        String path = uri.getRawPath() == null ? "" : uri.getRawPath();

        return HTTPS_SCHEME
            + "://"
            + uri.getHost().toLowerCase(Locale.ROOT)
            + port
            + path;
    }
}
