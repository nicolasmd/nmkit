package com.aiplatform.middleware.infrastructure.adapter.out.email.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.domain.user.Email;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Outbox end to end: enqueue in a transaction → row in PostgreSQL →
 * dispatcher → real SMTP server (Mailpit), checked through Mailpit's HTTP API.
 * The scheduler is disabled: the test drives the dispatcher itself.
 */
@SpringBootTest(properties = {
    "app.email.outbox.dispatcher.enabled=false",
    "app.frontend-url=https://app.example.com",
    "app.email.from=AI Platform <no-reply@example.com>"
})
@Testcontainers
class EmailOutboxIntegrationTest {

    private static final int MAILPIT_SMTP_PORT = 1025;
    private static final int MAILPIT_HTTP_PORT = 8025;

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Container
    static GenericContainer<?> mailpit = new GenericContainer<>("axllent/mailpit:v1.33.1")
        .withExposedPorts(MAILPIT_SMTP_PORT, MAILPIT_HTTP_PORT)
        .waitingFor(Wait.forHttp("/livez").forPort(MAILPIT_HTTP_PORT));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.mail.host", mailpit::getHost);
        registry.add("spring.mail.port", () -> mailpit.getMappedPort(MAILPIT_SMTP_PORT));
    }

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Autowired
    private EmailOutbox emailOutbox;

    @Autowired
    private EmailOutboxDispatcher dispatcher;

    @Autowired
    private EmailOutboxJpaRepository repository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void shouldDeliverEnqueuedEmailThroughSmtp() throws Exception {
        String recipient = uniqueRecipient();

        transactionTemplate.executeWithoutResult(status -> emailOutbox.enqueue(verification(recipient, "tok-123")));

        EmailOutboxJpaEntity pending = findByRecipient(recipient);
        assertThat(pending.getStatus()).isEqualTo(EmailOutboxStatus.PENDING);
        assertThat(pending.getParams()).containsEntry("token", "tok-123");

        assertThat(dispatcher.dispatchPending()).isEqualTo(1);

        EmailOutboxJpaEntity sent = findByRecipient(recipient);
        assertThat(sent.getStatus()).isEqualTo(EmailOutboxStatus.SENT);
        assertThat(sent.getSentAt()).isNotNull();
        assertThat(sent.getAttempts()).isEqualTo(1);
        // The token must not stay in the database once delivered
        assertThat(sent.getParams()).isEmpty();

        JsonNode message = mailpitMessageTo(recipient);
        assertThat(message.path("Subject").asString()).isEqualTo("Confirmez votre adresse email");
        assertThat(message.path("From").path("Address").asString()).isEqualTo("no-reply@example.com");
        assertThat(message.path("From").path("Name").asString()).isEqualTo("AI Platform");
        assertThat(message.path("HTML").asString())
            .contains("https://app.example.com/verify-email?token=tok-123")
            .contains("John");
        assertThat(message.path("Text").asString())
            .contains("https://app.example.com/verify-email?token=tok-123");
    }

    @Test
    void shouldDiscardEmailWhenTransactionRollsBack() {
        String recipient = uniqueRecipient();

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            emailOutbox.enqueue(verification(recipient, "tok"));
            throw new IllegalStateException("business failure after enqueue");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(repository.findAll())
            .extracting(EmailOutboxJpaEntity::getRecipient)
            .doesNotContain(recipient);
    }

    @Test
    void shouldNotDispatchEmailLockedByAnotherInstance() throws Exception {
        String recipient = uniqueRecipient();
        transactionTemplate.executeWithoutResult(status -> emailOutbox.enqueue(verification(recipient, "tok")));

        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService otherInstance = Executors.newSingleThreadExecutor();
        try {
            // Another instance holds the row lock (as if it were sending it)
            Future<?> holder = otherInstance.submit(() -> transactionTemplate.executeWithoutResult(status -> {
                assertThat(repository.lockNextDue(java.time.Instant.now())).isPresent();
                locked.countDown();
                awaitQuietly(release);
            }));
            assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();

            // SKIP LOCKED: no wait, no double send
            assertThat(dispatcher.dispatchPending()).isZero();
            assertThat(findByRecipient(recipient).getStatus()).isEqualTo(EmailOutboxStatus.PENDING);

            release.countDown();
            holder.get(10, TimeUnit.SECONDS);
        } finally {
            release.countDown();
            otherInstance.shutdownNow();
        }

        // Once released, the row is picked up normally
        assertThat(dispatcher.dispatchPending()).isEqualTo(1);
        assertThat(findByRecipient(recipient).getStatus()).isEqualTo(EmailOutboxStatus.SENT);
    }

    @Test
    void shouldNotRegisterSchedulerWhenDisabled() {
        assertThat(applicationContext.getBeansOfType(EmailOutboxScheduler.class)).isEmpty();
    }

    private static EmailMessage verification(String recipient, String token) {
        return new EmailMessage(
            new Email(recipient),
            EmailTemplate.EMAIL_VERIFICATION,
            Map.of("firstName", "John", "token", token)
        );
    }

    private static String uniqueRecipient() {
        return UUID.randomUUID() + "@example.com";
    }

    private EmailOutboxJpaEntity findByRecipient(String recipient) {
        List<EmailOutboxJpaEntity> rows = repository.findAll().stream()
            .filter(row -> row.getRecipient().equals(recipient))
            .toList();
        assertThat(rows).hasSize(1);
        return rows.getFirst();
    }

    /** Searches Mailpit for the message sent to the recipient, then fetches its full content. */
    private JsonNode mailpitMessageTo(String recipient) throws Exception {
        String query = URLEncoder.encode("to:\"" + recipient + "\"", StandardCharsets.UTF_8);
        JsonNode search = mailpitGet("/api/v1/search?query=" + query);
        assertThat(search.path("messages").size()).isEqualTo(1);

        String id = search.path("messages").get(0).path("ID").asString();
        return mailpitGet("/api/v1/message/" + id);
    }

    private JsonNode mailpitGet(String path) throws Exception {
        URI uri = URI.create("http://" + mailpit.getHost() + ":" + mailpit.getMappedPort(MAILPIT_HTTP_PORT) + path);
        HttpResponse<String> response = httpClient.send(
            HttpRequest.newBuilder(uri).GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        assertThat(response.statusCode()).isEqualTo(200);
        return jsonMapper.readTree(response.body());
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
