package com.aiplatform.middleware.infrastructure.adapter.out.email.content;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.owasp.html.Handler;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.HtmlSanitizer;
import org.owasp.html.HtmlStreamEventReceiver;
import org.owasp.html.HtmlStreamRenderer;
import org.owasp.html.PolicyFactory;

import com.aiplatform.middleware.application.port.out.onboarding.HtmlContentSanitizer;
import com.aiplatform.middleware.domain.onboarding.OnboardingPlaceholders;

/**
 * Whitelist cleaning of the HTML written by platform administrators
 * (OWASP java-html-sanitizer).
 *
 * <p>Kept: paragraphs, line breaks, bold, italic, underline, h2/h3 titles,
 * lists, quotes, horizontal rules; links in http(s) or mailto, or starting
 * with {@code {{frontendUrl}}} ({@code class="button"} allowed on links, to
 * render a call-to-action button); images in https. Everything else is
 * removed: scripts, styles, event handlers, other attributes and protocols.
 *
 * <p>The sanitizer encodes braces ({@code {{} becomes {@code {<!-- -->{} in
 * text and {@code %7b%7b} in URLs), which would break the variables: each
 * known variable is swapped for an alphanumeric marker before cleaning and
 * restored afterwards.
 */
public class OwaspHtmlContentSanitizer implements HtmlContentSanitizer {

    private static final String MARKER_START = "zzonbvar";
    private static final String MARKER_END = "zz";
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{\\s*([A-Za-z][A-Za-z0-9]*)\\s*\\}\\}");
    private static final Pattern MARKER = Pattern.compile(MARKER_START + "([A-Za-z][A-Za-z0-9]*)" + MARKER_END);

    private static final Pattern LINK_URL = Pattern.compile(
        "(?i)^(https?://|mailto:|" + MARKER_START + OnboardingPlaceholders.FRONTEND_URL + MARKER_END + ").*",
        Pattern.DOTALL
    );
    private static final Pattern IMAGE_URL = Pattern.compile("(?i)^https://.*", Pattern.DOTALL);
    private static final Pattern DIMENSION = Pattern.compile("\\d{1,4}");
    private static final String BUTTON_CLASS = "button";

    private static final PolicyFactory POLICY = new HtmlPolicyBuilder()
        .allowElements("p", "br", "strong", "b", "em", "i", "u", "h2", "h3", "ul", "ol", "li", "blockquote", "hr", "a", "img")
        .allowUrlProtocols("http", "https", "mailto")
        .allowAttributes("href").matching(LINK_URL).onElements("a")
        .allowAttributes("class").matching(Pattern.compile(BUTTON_CLASS)).onElements("a")
        .allowAttributes("src").matching(IMAGE_URL).onElements("img")
        .allowAttributes("alt").onElements("img")
        .allowAttributes("width", "height").matching(DIMENSION).onElements("img")
        .toFactory();

    /** Inline styles added by the email rendering (administrators cannot write styles). */
    private static final Map<String, String> EMAIL_STYLES = Map.ofEntries(
        Map.entry("p", "font-size:16px;line-height:1.5;margin:0 0 16px;"),
        Map.entry("h2", "font-size:20px;line-height:1.3;margin:0 0 16px;"),
        Map.entry("h3", "font-size:17px;line-height:1.3;margin:0 0 12px;"),
        Map.entry("ul", "font-size:16px;line-height:1.5;margin:0 0 16px;padding-left:24px;"),
        Map.entry("ol", "font-size:16px;line-height:1.5;margin:0 0 16px;padding-left:24px;"),
        Map.entry("li", "margin:0 0 4px;"),
        Map.entry("blockquote", "margin:0 0 16px;padding-left:12px;border-left:3px solid #d2d2d7;color:#424245;"),
        Map.entry("hr", "border:none;border-top:1px solid #d2d2d7;margin:24px 0;"),
        Map.entry("img", "max-width:100%;height:auto;"),
        Map.entry("a", "color:#2563eb;")
    );
    private static final String BUTTON_STYLE =
        "display:inline-block;background:#2563eb;color:#ffffff;text-decoration:none;"
            + "padding:12px 24px;border-radius:6px;font-size:16px;";

    @Override
    public String sanitize(String html) {
        return restoreVariables(POLICY.sanitize(protectVariables(html))).strip();
    }

    /**
     * Cleans {@code html} (whose variables are already filled in) and adds the
     * inline styles of the email layout.
     */
    public String toEmailHtml(String html) {
        StringBuilder out = new StringBuilder();
        HtmlStreamRenderer renderer = HtmlStreamRenderer.create(out, Handler.DO_NOTHING);
        HtmlSanitizer.sanitize(protectVariables(html), POLICY.apply(new StylingReceiver(renderer)));
        return restoreVariables(out.toString()).strip();
    }

    /** Plain-text version of {@code html}, for the text part of the email. */
    public String toPlainText(String html) {
        TextReceiver text = new TextReceiver();
        HtmlSanitizer.sanitize(protectVariables(html), POLICY.apply(text));
        return restoreVariables(text.result());
    }

    private static String protectVariables(String html) {
        Matcher matcher = VARIABLE.matcher(html == null ? "" : html);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String replacement = OnboardingPlaceholders.ALL.contains(name)
                ? MARKER_START + name + MARKER_END
                : matcher.group();
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static String restoreVariables(String html) {
        return MARKER.matcher(html).replaceAll("{{$1}}");
    }

    /** Adds the layout's inline styles to the elements kept by the policy. */
    private static final class StylingReceiver implements HtmlStreamEventReceiver {

        private final HtmlStreamEventReceiver delegate;

        private StylingReceiver(HtmlStreamEventReceiver delegate) {
            this.delegate = delegate;
        }

        @Override
        public void openDocument() {
            delegate.openDocument();
        }

        @Override
        public void closeDocument() {
            delegate.closeDocument();
        }

        @Override
        public void openTag(String elementName, List<String> attrs) {
            List<String> styled = new ArrayList<>();
            boolean button = false;
            for (int i = 0; i + 1 < attrs.size(); i += 2) {
                if ("class".equals(attrs.get(i))) {
                    button = BUTTON_CLASS.equals(attrs.get(i + 1));
                } else {
                    styled.add(attrs.get(i));
                    styled.add(attrs.get(i + 1));
                }
            }
            String style = button ? BUTTON_STYLE : EMAIL_STYLES.get(elementName);
            if (style != null) {
                styled.add("style");
                styled.add(style);
            }
            delegate.openTag(elementName, styled);
        }

        @Override
        public void closeTag(String elementName) {
            delegate.closeTag(elementName);
        }

        @Override
        public void text(String text) {
            delegate.text(text);
        }
    }

    /**
     * Collects the text: blocks are separated by a blank line, list items
     * start with a dash, a link is followed by its URL in parentheses.
     */
    private static final class TextReceiver implements HtmlStreamEventReceiver {

        private final StringBuilder out = new StringBuilder();
        private final Deque<LinkState> links = new ArrayDeque<>();

        private record LinkState(String href, int textStart) {
        }

        @Override
        public void openDocument() {
        }

        @Override
        public void closeDocument() {
        }

        @Override
        public void openTag(String elementName, List<String> attrs) {
            switch (elementName) {
                case "br" -> out.append('\n');
                case "li" -> out.append("\n- ");
                case "hr" -> out.append("\n\n----\n\n");
                case "img" -> {
                    String alt = attribute(attrs, "alt");
                    if (alt != null && !alt.isBlank()) {
                        out.append(alt.strip());
                    }
                }
                case "a" -> links.push(new LinkState(attribute(attrs, "href"), out.length()));
                case "p", "h2", "h3", "ul", "ol", "blockquote" -> out.append("\n\n");
                default -> { }
            }
        }

        @Override
        public void closeTag(String elementName) {
            switch (elementName) {
                case "a" -> {
                    LinkState link = links.isEmpty() ? null : links.pop();
                    if (link != null && link.href() != null) {
                        String label = out.substring(link.textStart()).strip();
                        if (!label.equals(link.href())) {
                            out.append(" (").append(link.href()).append(')');
                        }
                    }
                }
                case "p", "h2", "h3", "ul", "ol", "blockquote" -> out.append("\n\n");
                default -> { }
            }
        }

        @Override
        public void text(String text) {
            // HTML whitespace collapsing: source line breaks are not text line breaks
            out.append(text.replaceAll("\\s+", " "));
        }

        private String result() {
            return out.toString()
                .lines()
                .map(String::strip)
                .reduce((a, b) -> a + "\n" + b)
                .orElse("")
                .replaceAll("\n{3,}", "\n\n")
                .strip();
        }

        private static String attribute(List<String> attrs, String name) {
            for (int i = 0; i + 1 < attrs.size(); i += 2) {
                if (name.equals(attrs.get(i))) {
                    return attrs.get(i + 1);
                }
            }
            return null;
        }
    }
}
