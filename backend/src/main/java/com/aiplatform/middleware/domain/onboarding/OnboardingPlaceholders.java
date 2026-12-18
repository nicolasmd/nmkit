package com.aiplatform.middleware.domain.onboarding;

import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Variables an administrator may write in the subject or the body of an
 * onboarding email, as {@code {{name}}} (spaces inside the braces allowed).
 * The list is closed: anything else between double braces is refused when
 * the email is saved, so a typo does not reach users.
 */
public final class OnboardingPlaceholders {

    /** First name of the recipient. */
    public static final String FIRST_NAME = "firstName";
    /** Base URL of the frontend, without trailing slash (e.g. in a link: {@code {{frontendUrl}}/organizations}). */
    public static final String FRONTEND_URL = "frontendUrl";

    public static final Set<String> ALL = Set.of(FIRST_NAME, FRONTEND_URL);

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([^{}]*?)\\s*\\}\\}");

    private OnboardingPlaceholders() {
    }

    /**
     * @throws InvalidOnboardingEmailException if the text holds a variable outside {@link #ALL}
     */
    public static void requireKnown(String text, String field) {
        Set<String> unknown = new TreeSet<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            if (!ALL.contains(matcher.group(1))) {
                unknown.add("{{" + matcher.group(1) + "}}");
            }
        }
        if (!unknown.isEmpty()) {
            throw new InvalidOnboardingEmailException(
                "Unknown variable(s) in " + field + ": " + String.join(", ", unknown)
                    + ". Allowed: {{" + String.join("}}, {{", new TreeSet<>(ALL)) + "}}"
            );
        }
    }

    /** Replaces each known variable by {@code valueOf(name)}; unknown ones are left as they are. */
    public static String replace(String text, Function<String, String> valueOf) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String replacement = ALL.contains(name) ? valueOf.apply(name) : matcher.group();
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
