package com.aiplatform.middleware.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailArchivedException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailContent;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailNotFoundException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;
import com.aiplatform.middleware.application.port.in.admin.onboarding.create.CreateOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.get.GetOnboardingEmailQuery;
import com.aiplatform.middleware.application.port.in.admin.onboarding.list.ListOnboardingEmailsQuery;
import com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest.SendTestOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.ChangeOnboardingEmailStatusCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.OnboardingEmailTransition;
import com.aiplatform.middleware.application.port.in.admin.onboarding.update.UpdateOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.onboarding.HtmlContentSanitizer;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.application.port.out.user.UnsubscribeTokenSigner;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.onboarding.OnboardingEmailMessages;
import com.aiplatform.middleware.domain.onboarding.InvalidOnboardingEmailException;
import com.aiplatform.middleware.domain.onboarding.OnboardingAudience;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailStatus;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.support.RecordingAuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;

/** The administration use cases of the onboarding sequence. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OnboardingEmailAdministrationServicesTest {

    private static final Instant CREATED_AT = Instant.parse("2026-03-01T08:00:00Z");
    private static final Instant NOW = Instant.parse("2026-03-10T08:00:00Z");

    /** Stands for the whitelist cleaning: drops a known dangerous fragment. */
    private static final HtmlContentSanitizer SANITIZER = html -> html.replace("<script>x</script>", "");

    @Mock
    private OnboardingEmailRepository repository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailOutbox emailOutbox;

    @Mock
    private UnsubscribeTokenSigner signer;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private PlatformAccessPolicy policy;
    private User admin;
    private User regularUser;

    @BeforeEach
    void setUp() {
        policy = new PlatformAccessPolicy(userRepository);
        admin = User.create(new Email("admin@acme.com"), "Ada", "Admin", CREATED_AT);
        admin.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, CREATED_AT);
        regularUser = User.create(new Email("john@acme.com"), "John", "Doe", CREATED_AT);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(userRepository.findById(regularUser.getId())).thenReturn(Optional.of(regularUser));
        when(signer.sign(any())).thenReturn("signed");
    }

    private static OnboardingEmailContent content(String bodyHtml) {
        return new OnboardingEmailContent("Welcome", 1, OnboardingAudience.ALL, "Hi {{firstName}}", bodyHtml);
    }

    private OnboardingEmail stored(OnboardingEmailStatus status) {
        OnboardingEmail email = OnboardingEmail.create("Welcome", 1, OnboardingAudience.ALL, "Hi", "<p>Hello</p>", CREATED_AT);
        switch (status) {
            case ACTIVE -> email.activate(CREATED_AT);
            case ARCHIVED -> email.archive(CREATED_AT);
            case PAUSED -> { }
        }
        when(repository.findById(email.getId())).thenReturn(Optional.of(email));
        return email;
    }

    // ---------- Create ----------

    @Test
    void shouldCreatePausedEmailWithCleanedBody() {
        CreateOnboardingEmailService service = new CreateOnboardingEmailService(repository, SANITIZER, policy, clock, auditLog);

        OnboardingEmailView view = service.execute(new CreateOnboardingEmailCommand(
            admin.getId(), content("<p>Hello {{firstName}}</p><script>x</script>")));

        assertThat(view.status()).isEqualTo(OnboardingEmailStatus.PAUSED);
        assertThat(view.bodyHtml()).isEqualTo("<p>Hello {{firstName}}</p>");
        assertThat(view.createdAt()).isEqualTo(NOW);
        ArgumentCaptor<OnboardingEmail> saved = ArgumentCaptor.forClass(OnboardingEmail.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getBodyHtml()).isEqualTo("<p>Hello {{firstName}}</p>");
        assertThat(auditLog.single().action()).isEqualTo(AuditAction.ONBOARDING_EMAIL_CREATED);
        assertThat(auditLog.single().actorId()).contains(admin.getId());
        assertThat(auditLog.single().details()).containsEntry("status", "PAUSED");
    }

    @Test
    void shouldRejectUnknownVariableBeforeCleaning() {
        CreateOnboardingEmailService service = new CreateOnboardingEmailService(repository, SANITIZER, policy, clock, auditLog);

        assertThatThrownBy(() -> service.execute(new CreateOnboardingEmailCommand(
            admin.getId(), content("<p>{{first name}}</p>"))))
            .isInstanceOf(InvalidOnboardingEmailException.class)
            .hasMessageContaining("{{first name}}");
        verify(repository, never()).save(any());
    }

    @Test
    void shouldRejectBodyEmptiedByTheCleaning() {
        CreateOnboardingEmailService service = new CreateOnboardingEmailService(repository, SANITIZER, policy, clock, auditLog);

        assertThatThrownBy(() -> service.execute(new CreateOnboardingEmailCommand(
            admin.getId(), content("<script>x</script>"))))
            .isInstanceOf(InvalidOnboardingEmailException.class)
            .hasMessage("Body must not be empty");
    }

    @Test
    void shouldReserveEveryUseCaseToPlatformAdministrators() {
        UserId requester = regularUser.getId();
        OnboardingEmailId id = stored(OnboardingEmailStatus.PAUSED).getId();

        assertThatThrownBy(() -> new CreateOnboardingEmailService(repository, SANITIZER, policy, clock, auditLog)
            .execute(new CreateOnboardingEmailCommand(requester, content("<p>x</p>"))))
            .isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> new UpdateOnboardingEmailService(repository, SANITIZER, policy, clock, auditLog)
            .execute(new UpdateOnboardingEmailCommand(id, requester, content("<p>x</p>"))))
            .isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> new ChangeOnboardingEmailStatusService(repository, policy, clock, auditLog)
            .execute(new ChangeOnboardingEmailStatusCommand(id, requester, OnboardingEmailTransition.ACTIVATE)))
            .isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> sendTestService().execute(new SendTestOnboardingEmailCommand(id, requester)))
            .isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> new ListOnboardingEmailsService(repository, policy)
            .execute(new ListOnboardingEmailsQuery(requester, false)))
            .isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> new GetOnboardingEmailService(repository, policy)
            .execute(new GetOnboardingEmailQuery(id, requester)))
            .isInstanceOf(PlatformAccessDeniedException.class);
        verify(repository, never()).save(any());
        verify(emailOutbox, never()).enqueue(any());
        assertThat(auditLog.events()).isEmpty();
    }

    // ---------- Read ----------

    @Test
    void shouldListAndGetEmails() {
        OnboardingEmail email = stored(OnboardingEmailStatus.ACTIVE);
        when(repository.findAll(true)).thenReturn(List.of(email));

        assertThat(new ListOnboardingEmailsService(repository, policy)
            .execute(new ListOnboardingEmailsQuery(admin.getId(), true)))
            .extracting(OnboardingEmailView::id)
            .containsExactly(email.getId().value());
        assertThat(new GetOnboardingEmailService(repository, policy)
            .execute(new GetOnboardingEmailQuery(email.getId(), admin.getId())).name())
            .isEqualTo("Welcome");
        assertThatThrownBy(() -> new GetOnboardingEmailService(repository, policy)
            .execute(new GetOnboardingEmailQuery(OnboardingEmailId.generate(), admin.getId())))
            .isInstanceOf(OnboardingEmailNotFoundException.class);
    }

    // ---------- Update ----------

    @Test
    void shouldUpdateWithCleanedBody() {
        OnboardingEmail email = stored(OnboardingEmailStatus.ACTIVE);
        UpdateOnboardingEmailService service = new UpdateOnboardingEmailService(repository, SANITIZER, policy, clock, auditLog);

        OnboardingEmailView view = service.execute(new UpdateOnboardingEmailCommand(
            email.getId(), admin.getId(), content("<p>New</p><script>x</script>")));

        assertThat(view.bodyHtml()).isEqualTo("<p>New</p>");
        assertThat(view.status()).isEqualTo(OnboardingEmailStatus.ACTIVE);
        assertThat(view.updatedAt()).isEqualTo(NOW);
        verify(repository).save(email);
        assertThat(auditLog.actions()).containsExactly(AuditAction.ONBOARDING_EMAIL_UPDATED);
    }

    @Test
    void shouldNotWriteWhenNothingChanged() {
        OnboardingEmail email = stored(OnboardingEmailStatus.PAUSED);
        UpdateOnboardingEmailService service = new UpdateOnboardingEmailService(repository, SANITIZER, policy, clock, auditLog);

        service.execute(new UpdateOnboardingEmailCommand(email.getId(), admin.getId(),
            new OnboardingEmailContent("Welcome", 1, OnboardingAudience.ALL, "Hi", "<p>Hello</p>")));

        verify(repository, never()).save(any());
        assertThat(auditLog.events()).isEmpty();
    }

    @Test
    void shouldRefuseToUpdateArchivedOrUnknownEmail() {
        OnboardingEmail archived = stored(OnboardingEmailStatus.ARCHIVED);
        UpdateOnboardingEmailService service = new UpdateOnboardingEmailService(repository, SANITIZER, policy, clock, auditLog);

        assertThatThrownBy(() -> service.execute(new UpdateOnboardingEmailCommand(
            archived.getId(), admin.getId(), content("<p>x</p>"))))
            .isInstanceOf(OnboardingEmailArchivedException.class);
        assertThatThrownBy(() -> service.execute(new UpdateOnboardingEmailCommand(
            OnboardingEmailId.generate(), admin.getId(), content("<p>x</p>"))))
            .isInstanceOf(OnboardingEmailNotFoundException.class);
    }

    // ---------- Status ----------

    @Test
    void shouldChangeStatusAndSaveOnlyWhenItChanges() {
        OnboardingEmail email = stored(OnboardingEmailStatus.PAUSED);
        ChangeOnboardingEmailStatusService service = new ChangeOnboardingEmailStatusService(repository, policy, clock, auditLog);

        OnboardingEmailView activated = service.execute(new ChangeOnboardingEmailStatusCommand(
            email.getId(), admin.getId(), OnboardingEmailTransition.ACTIVATE));
        service.execute(new ChangeOnboardingEmailStatusCommand(
            email.getId(), admin.getId(), OnboardingEmailTransition.ACTIVATE));

        assertThat(activated.status()).isEqualTo(OnboardingEmailStatus.ACTIVE);
        verify(repository, times(1)).save(email);
        assertThat(auditLog.actions()).containsExactly(AuditAction.ONBOARDING_EMAIL_ACTIVATED);
    }

    @Test
    void shouldOnlyAllowArchivingAnArchivedEmailAgain() {
        OnboardingEmail archived = stored(OnboardingEmailStatus.ARCHIVED);
        ChangeOnboardingEmailStatusService service = new ChangeOnboardingEmailStatusService(repository, policy, clock, auditLog);

        assertThat(service.execute(new ChangeOnboardingEmailStatusCommand(
            archived.getId(), admin.getId(), OnboardingEmailTransition.ARCHIVE)).status())
            .isEqualTo(OnboardingEmailStatus.ARCHIVED);
        assertThatThrownBy(() -> service.execute(new ChangeOnboardingEmailStatusCommand(
            archived.getId(), admin.getId(), OnboardingEmailTransition.ACTIVATE)))
            .isInstanceOf(OnboardingEmailArchivedException.class);
        assertThatThrownBy(() -> service.execute(new ChangeOnboardingEmailStatusCommand(
            archived.getId(), admin.getId(), OnboardingEmailTransition.PAUSE)))
            .isInstanceOf(OnboardingEmailArchivedException.class);
        verify(repository, never()).save(any());
    }

    // ---------- Test email ----------

    @Test
    void shouldSendTheEmailToTheAdministratorEvenWhenPaused() {
        OnboardingEmail email = stored(OnboardingEmailStatus.PAUSED);

        sendTestService().execute(new SendTestOnboardingEmailCommand(email.getId(), admin.getId()));

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(message.capture());
        assertThat(message.getValue().to()).isEqualTo(admin.getEmail());
        assertThat(message.getValue().template()).isEqualTo(EmailTemplate.ONBOARDING);
        assertThat(message.getValue().params())
            .containsEntry("firstName", "Ada")
            .containsEntry("subject", "Hi")
            .containsEntry("bodyHtml", "<p>Hello</p>");
        assertThat(auditLog.actions()).containsExactly(AuditAction.ONBOARDING_EMAIL_TEST_SENT);
    }

    @Test
    void shouldRefuseToSendUnknownEmail() {
        assertThatThrownBy(() -> sendTestService().execute(
            new SendTestOnboardingEmailCommand(OnboardingEmailId.generate(), admin.getId())))
            .isInstanceOf(OnboardingEmailNotFoundException.class);
    }

    private SendTestOnboardingEmailService sendTestService() {
        return new SendTestOnboardingEmailService(repository, new OnboardingEmailMessages(signer), emailOutbox, policy, clock, auditLog);
    }
}
