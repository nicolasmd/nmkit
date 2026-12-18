package com.aiplatform.middleware.infrastructure.adapter.out.email.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.infrastructure.adapter.out.email.EmailSender;
import com.aiplatform.middleware.infrastructure.adapter.out.email.RenderedEmail;
import com.aiplatform.middleware.infrastructure.adapter.out.email.template.ThymeleafEmailRenderer;

@ExtendWith(MockitoExtension.class)
class EmailOutboxDispatcherTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration INITIAL_BACKOFF = Duration.ofMinutes(1);

    @Mock
    private EmailOutboxJpaRepository repository;

    @Mock
    private ThymeleafEmailRenderer renderer;

    @Mock
    private EmailSender sender;

    @Mock
    private TransactionTemplate transactionTemplate;

    private EmailOutboxDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        // Runs the callback inline, as a real transaction would
        when(transactionTemplate.execute(any())).thenAnswer(invocation ->
            invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null));

        dispatcher = newDispatcher(20);
    }

    @Test
    void shouldSendDueEmailAndPurgeParams() {
        EmailOutboxJpaEntity email = pending();
        RenderedEmail rendered = new RenderedEmail("john@acme.com", "Subject", "<p>html</p>", "text");
        when(repository.lockNextDue(NOW)).thenReturn(Optional.of(email), Optional.empty());
        when(renderer.render("john@acme.com", "EMAIL_VERIFICATION", Map.of("firstName", "John", "token", "secret")))
            .thenReturn(rendered);

        int processed = dispatcher.dispatchPending();

        assertThat(processed).isEqualTo(1);
        verify(sender).send(rendered);
        assertThat(email.getStatus()).isEqualTo(EmailOutboxStatus.SENT);
        assertThat(email.getAttempts()).isEqualTo(1);
        assertThat(email.getSentAt()).isEqualTo(NOW);
        assertThat(email.getParams()).isEmpty();
        assertThat(email.getLastError()).isNull();
    }

    @Test
    void shouldDoNothingWhenNoEmailIsDue() {
        when(repository.lockNextDue(NOW)).thenReturn(Optional.empty());

        assertThat(dispatcher.dispatchPending()).isZero();

        verify(sender, never()).send(any());
    }

    @Test
    void shouldScheduleRetryWithBackoffOnFirstFailure() {
        EmailOutboxJpaEntity email = givenSendFails();

        dispatcher.dispatchPending();

        assertThat(email.getStatus()).isEqualTo(EmailOutboxStatus.PENDING);
        assertThat(email.getAttempts()).isEqualTo(1);
        assertThat(email.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(1)));
        assertThat(email.getLastError())
            .contains(MailSendException.class.getName())
            .contains("SMTP down");
        assertThat(email.getParams()).containsKey("token");
    }

    @Test
    void shouldDoubleBackoffOnEachFailure() {
        EmailOutboxJpaEntity email = givenSendFails();
        // Two previous failures: this is attempt 3, so the delay is 1m × 2² = 4m
        email.markAttemptFailed("first", NOW);
        email.markAttemptFailed("second", NOW);

        dispatcher.dispatchPending();

        assertThat(email.getAttempts()).isEqualTo(3);
        assertThat(email.getStatus()).isEqualTo(EmailOutboxStatus.PENDING);
        assertThat(email.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(4)));
    }

    @Test
    void shouldMarkFailedAfterMaxAttempts() {
        EmailOutboxJpaEntity email = givenSendFails();
        for (int i = 1; i < MAX_ATTEMPTS; i++) {
            email.markAttemptFailed("previous", NOW);
        }

        dispatcher.dispatchPending();

        assertThat(email.getAttempts()).isEqualTo(MAX_ATTEMPTS);
        assertThat(email.getStatus()).isEqualTo(EmailOutboxStatus.FAILED);
        assertThat(email.getSentAt()).isNull();
    }

    @Test
    void shouldRetryWhenRenderingFails() {
        EmailOutboxJpaEntity email = pending();
        when(repository.lockNextDue(NOW)).thenReturn(Optional.of(email), Optional.empty());
        when(renderer.render(anyString(), anyString(), anyMap()))
            .thenThrow(new IllegalArgumentException("No enum constant"));

        dispatcher.dispatchPending();

        verify(sender, never()).send(any());
        assertThat(email.getStatus()).isEqualTo(EmailOutboxStatus.PENDING);
        assertThat(email.getAttempts()).isEqualTo(1);
    }

    @Test
    void shouldKeepGoingAfterAFailure() {
        EmailOutboxJpaEntity failing = pending();
        EmailOutboxJpaEntity succeeding = pending();
        RenderedEmail first = new RenderedEmail("a@acme.com", "s", "h", "t");
        RenderedEmail second = new RenderedEmail("b@acme.com", "s", "h", "t");
        when(repository.lockNextDue(NOW)).thenReturn(Optional.of(failing), Optional.of(succeeding), Optional.empty());
        when(renderer.render(anyString(), anyString(), anyMap())).thenReturn(first, second);
        doThrow(new MailSendException("SMTP down")).when(sender).send(first);

        assertThat(dispatcher.dispatchPending()).isEqualTo(2);

        assertThat(failing.getStatus()).isEqualTo(EmailOutboxStatus.PENDING);
        assertThat(succeeding.getStatus()).isEqualTo(EmailOutboxStatus.SENT);
    }

    @Test
    void shouldStopAtBatchSize() {
        dispatcher = newDispatcher(2);
        when(repository.lockNextDue(NOW)).thenAnswer(invocation -> Optional.of(pending()));
        when(renderer.render(anyString(), anyString(), anyMap()))
            .thenReturn(new RenderedEmail("john@acme.com", "s", "h", "t"));

        assertThat(dispatcher.dispatchPending()).isEqualTo(2);

        verify(sender, times(2)).send(any());
        verify(transactionTemplate, times(2)).execute(any());
    }

    @Test
    void shouldTruncateLongErrors() {
        EmailOutboxJpaEntity email = pending();
        when(repository.lockNextDue(NOW)).thenReturn(Optional.of(email), Optional.empty());
        when(renderer.render(anyString(), anyString(), anyMap()))
            .thenThrow(new IllegalStateException("x".repeat(5000)));

        dispatcher.dispatchPending();

        assertThat(email.getLastError()).hasSize(EmailOutboxJpaEntity.LAST_ERROR_MAX_LENGTH);
    }

    private EmailOutboxJpaEntity givenSendFails() {
        EmailOutboxJpaEntity email = pending();
        RenderedEmail rendered = new RenderedEmail("john@acme.com", "s", "h", "t");
        when(repository.lockNextDue(NOW)).thenReturn(Optional.of(email), Optional.empty());
        when(renderer.render(anyString(), anyString(), anyMap())).thenReturn(rendered);
        doThrow(new MailSendException("SMTP down")).when(sender).send(rendered);
        return email;
    }

    private EmailOutboxDispatcher newDispatcher(int batchSize) {
        return new EmailOutboxDispatcher(
            repository, renderer, sender, transactionTemplate,
            Clock.fixed(NOW, ZoneOffset.UTC), MAX_ATTEMPTS, INITIAL_BACKOFF, batchSize
        );
    }

    private static EmailOutboxJpaEntity pending() {
        return EmailOutboxJpaEntity.pending(
            "john@acme.com",
            "EMAIL_VERIFICATION",
            Map.of("firstName", "John", "token", "secret"),
            NOW.minusSeconds(60)
        );
    }
}
