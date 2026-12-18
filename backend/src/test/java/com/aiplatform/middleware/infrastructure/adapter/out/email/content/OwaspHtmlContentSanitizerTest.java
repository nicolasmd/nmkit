package com.aiplatform.middleware.infrastructure.adapter.out.email.content;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OwaspHtmlContentSanitizerTest {

    private final OwaspHtmlContentSanitizer sanitizer = new OwaspHtmlContentSanitizer();

    // ---------- Cleaning on save ----------

    @Test
    void shouldKeepTheAllowedFormatting() {
        String html = "<h2>Title</h2><p>A <strong>b</strong> <em>c</em> <u>d</u><br>e</p>"
            + "<ul><li>one</li></ul><ol><li>two</li></ol><blockquote>q</blockquote><hr>";

        assertThat(sanitizer.sanitize(html))
            .contains("<h2>Title</h2>", "<strong>b</strong>", "<em>c</em>", "<u>d</u>", "<br />",
                "<ul><li>one</li></ul>", "<ol><li>two</li></ol>", "<blockquote>q</blockquote>", "<hr />");
    }

    @Test
    void shouldRemoveScriptsStylesHandlersAndUnknownTags() {
        String html = "<script>alert(1)</script><style>p{}</style>"
            + "<p style=\"color:red\" onclick=\"x()\" class=\"big\" id=\"p1\">Text</p>"
            + "<iframe src=\"https://evil.com\"></iframe><table><tr><td>cell</td></tr></table>";

        assertThat(sanitizer.sanitize(html))
            .isEqualTo("<p>Text</p>cell");
    }

    @Test
    void shouldKeepOnlySafeLinksAndHttpsImages() {
        String html = "<a href=\"https://ok.com\">a</a><a href=\"mailto:help@acme.com\">b</a>"
            + "<a href=\"javascript:alert(1)\">c</a><a href=\"/relative\">d</a><a href=\"data:text/html,x\">e</a>"
            + "<img src=\"https://cdn.acme.com/logo.png\" alt=\"Logo\" width=\"120\" onerror=\"x()\">"
            + "<img src=\"http://cdn.acme.com/logo.png\">";

        String clean = sanitizer.sanitize(html);

        assertThat(clean)
            .contains("<a href=\"https://ok.com\">a</a>", "<a href=\"mailto:help&#64;acme.com\">b</a>")
            .contains("c", "d", "e")
            .doesNotContain("javascript", "/relative", "data:", "onerror", "http://cdn")
            .contains("<img src=\"https://cdn.acme.com/logo.png\" alt=\"Logo\" width=\"120\" />");
    }

    @Test
    void shouldKeepVariablesInTextAndInFrontendLinks() {
        String html = "<p>Bonjour {{firstName}}, {{ firstName }}</p>"
            + "<p><a class=\"button\" href=\"{{frontendUrl}}/organizations?tab=1\">Go</a></p>";

        assertThat(sanitizer.sanitize(html))
            .isEqualTo("<p>Bonjour {{firstName}}, {{firstName}}</p>"
                + "<p><a class=\"button\" href=\"{{frontendUrl}}/organizations?tab&#61;1\">Go</a></p>");
    }

    @Test
    void shouldOnlyAllowTheButtonClassOnLinks() {
        assertThat(sanitizer.sanitize("<a class=\"evil\" href=\"https://ok.com\">a</a><p class=\"button\">p</p>"))
            .isEqualTo("<a href=\"https://ok.com\">a</a><p>p</p>");
    }

    // ---------- Email rendering ----------

    @Test
    void shouldAddInlineStylesForTheEmail() {
        String html = sanitizer.toEmailHtml(
            "<p>Text <a href=\"https://ok.com\">link</a></p><p><a class=\"button\" href=\"https://ok.com\">Go</a></p>"
        );

        assertThat(html)
            .contains("<p style=\"font-size:16px;line-height:1.5;margin:0 0 16px;\">")
            .contains("<a href=\"https://ok.com\" style=\"color:#2563eb;\">link</a>")
            .contains("<a href=\"https://ok.com\" style=\"display:inline-block;background:#2563eb;")
            .doesNotContain("class=");
    }

    @Test
    void shouldConvertToReadablePlainText() {
        String text = sanitizer.toPlainText("""
            <h2>Welcome</h2>
            <p>Hello   John,<br>second line &amp; more</p>
            <ul><li>one</li><li>two</li></ul>
            <p><a href="https://ok.com/start">Start now</a> or https://ok.com</p>
            <p><a href="https://ok.com">https://ok.com</a></p>
            <img src="https://cdn/logo.png" alt="Logo">
            """);

        assertThat(text).isEqualTo("""
            Welcome

            Hello John,
            second line & more

            - one
            - two

            Start now (https://ok.com/start) or https://ok.com

            https://ok.com

            Logo""");
    }
}
