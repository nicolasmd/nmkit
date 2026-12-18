package com.aiplatform.middleware.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.testcontainers.containers.GenericContainer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads the emails received by a Mailpit container (HTTP API). */
public final class MailpitClient {

    public static final int SMTP_PORT = 1025;
    public static final int HTTP_PORT = 8025;

    private final GenericContainer<?> mailpit;
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public MailpitClient(GenericContainer<?> mailpit) {
        this.mailpit = mailpit;
    }

    /** Number of emails received by this address whose subject contains the text. */
    public int count(String to, String subject) throws Exception {
        return search(to, subject).path("messages").size();
    }

    /** Text body of the only email received by this address whose subject contains the text. */
    public String text(String to, String subject) throws Exception {
        JsonNode search = search(to, subject);
        assertThat(search.path("messages").size()).as("emails to %s about \"%s\"", to, subject).isEqualTo(1);
        return get("/api/v1/message/" + search.path("messages").get(0).path("ID").asString())
            .path("Text").asString();
    }

    /** First capture group of the pattern in the text of the only matching email (e.g. a link token). */
    public String extract(String to, String subject, Pattern pattern) throws Exception {
        Matcher matcher = pattern.matcher(text(to, subject));
        assertThat(matcher.find()).as("pattern %s in the email", pattern).isTrue();
        return matcher.group(1);
    }

    private JsonNode search(String to, String subject) throws Exception {
        String query = URLEncoder.encode("to:\"" + to + "\" subject:\"" + subject + "\"", StandardCharsets.UTF_8);
        return get("/api/v1/search?query=" + query);
    }

    private JsonNode get(String path) throws Exception {
        URI uri = URI.create("http://" + mailpit.getHost() + ":" + mailpit.getMappedPort(HTTP_PORT) + path);
        HttpResponse<String> response = httpClient.send(
            HttpRequest.newBuilder(uri).GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        assertThat(response.statusCode()).isEqualTo(200);
        return jsonMapper.readTree(response.body());
    }
}
