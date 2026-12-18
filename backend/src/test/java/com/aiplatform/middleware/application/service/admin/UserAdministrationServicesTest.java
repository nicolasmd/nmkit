package com.aiplatform.middleware.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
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
import com.aiplatform.middleware.application.port.in.admin.audit.AuditEventView;
import com.aiplatform.middleware.application.port.in.admin.audit.list.ListAuditEventsQuery;
import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.PlatformAdminRuleViolationException;
import com.aiplatform.middleware.application.port.in.admin.user.PlatformAdminRuleViolationException.Reason;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;
import com.aiplatform.middleware.application.port.in.admin.user.get.GetUserQuery;
import com.aiplatform.middleware.application.port.in.admin.user.list.ListUsersQuery;
import com.aiplatform.middleware.application.port.in.admin.user.list.ListUsersResult;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.audit.AuditEventCriteria;
import com.aiplatform.middleware.application.port.out.audit.AuditEventRepository;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.out.user.UserSearchCriteria;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.domain.user.UserStatus;
import com.aiplatform.middleware.support.RecordingAuditLog;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserAdministrationServicesTest {

    private static final Instant CREATED_AT = Instant.parse("2026-03-01T08:00:00Z");
    private static final Instant NOW = Instant.parse("2026-03-10T08:00:00Z");

    @Mock private UserRepository userRepository;
    @Mock private OrganizationMembershipRepository membershipRepository;
    @Mock private OrganizationRepository organizationRepository;
    @Mock private AuditEventRepository auditEventRepository;
    @Mock private EmailOutbox emailOutbox;

    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private PlatformAccessPolicy policy;
    private PlatformAdminGuard guard;
    private AdminUserNotifier notifier;
    private AdminUserViews views;

    private User admin;
    private User otherAdmin;
    private User jane;

    @BeforeEach
    void setUp() {
        policy = new PlatformAccessPolicy(userRepository);
        guard = new PlatformAdminGuard(userRepository, policy);
        notifier = new AdminUserNotifier(auditLog, emailOutbox);
        views = new AdminUserViews(membershipRepository, organizationRepository);

        admin = stored(user("admin@acme.com", true));
        otherAdmin = stored(user("other.admin@acme.com", true));
        jane = stored(user("jane@acme.com", false));
        when(userRepository.lockActivePlatformAdmins()).thenReturn(List.of(admin, otherAdmin));
        when(membershipRepository.findByUserId(any())).thenReturn(List.of());
        when(organizationRepository.findAllByIds(any())).thenReturn(List.of());
    }

    private static User user(String email, boolean platformAdmin) {
        User user = User.create(new Email(email), "First", "Last", CREATED_AT);
        if (platformAdmin) {
            user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, CREATED_AT);
        }
        return user;
    }

    private User stored(User user) {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        return user;
    }

    private AdminUserCommand on(User target) {
        return new AdminUserCommand(target.getId(), admin.getId());
    }

    private SuspendUserService suspend() {
        return new SuspendUserService(userRepository, guard, notifier, views, clock);
    }

    private UnsuspendUserService unsuspend() {
        return new UnsuspendUserService(userRepository, policy, notifier, views, clock);
    }

    private GrantPlatformAdminService grant() {
        return new GrantPlatformAdminService(userRepository, policy, notifier, views, clock);
    }

    private RevokePlatformAdminService revoke() {
        return new RevokePlatformAdminService(userRepository, guard, notifier, views, clock);
    }

    private void assertNotified(User target, AuditAction action, EmailTemplate template) {
        AuditEvent event = auditLog.single();
        assertThat(event.action()).isEqualTo(action);
        assertThat(event.actorId()).contains(admin.getId());
        assertThat(event.targetType()).isEqualTo(AuditTargetType.USER);
        assertThat(event.targetId()).isEqualTo(target.getId().value().toString());
        assertThat(event.occurredAt()).isEqualTo(NOW);

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(message.capture());
        assertThat(message.getValue().to()).isEqualTo(target.getEmail());
        assertThat(message.getValue().template()).isEqualTo(template);
    }

    private void assertNothingWritten() {
        verify(userRepository, never()).save(any());
        verifyNoInteractions(emailOutbox);
        assertThat(auditLog.events()).isEmpty();
    }

    // ---------- Access ----------

    @Test
    void shouldReserveEveryUseCaseToPlatformAdministrators() {
        AdminUserCommand byJane = new AdminUserCommand(otherAdmin.getId(), jane.getId());

        assertThatThrownBy(() -> new ListUsersService(userRepository, policy).execute(new ListUsersQuery(
            jane.getId(), Optional.empty(), Optional.empty(), false, 0, 20)))
            .isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> new GetUserService(userRepository, views, policy)
            .execute(new GetUserQuery(admin.getId(), jane.getId())))
            .isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> suspend().execute(byJane)).isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> unsuspend().execute(byJane)).isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> grant().execute(byJane)).isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> revoke().execute(byJane)).isInstanceOf(PlatformAccessDeniedException.class);
        assertThatThrownBy(() -> new ListAuditEventsService(auditEventRepository, userRepository, policy)
            .execute(auditQuery(jane)))
            .isInstanceOf(PlatformAccessDeniedException.class);
        assertNothingWritten();
    }

    @Test
    void shouldDenyARequesterWhoLostTheRoleWhileWaitingForTheLock() {
        // Re-read under lock: the requester is no longer among the active administrators
        when(userRepository.lockActivePlatformAdmins()).thenReturn(List.of(otherAdmin));

        assertThatThrownBy(() -> revoke().execute(on(otherAdmin))).isInstanceOf(PlatformAccessDeniedException.class);
        assertNothingWritten();
    }

    @Test
    void shouldReportAnUnknownUser() {
        AdminUserCommand unknown = new AdminUserCommand(
            UserId.generate(), admin.getId());

        assertThatThrownBy(() -> suspend().execute(unknown)).isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> unsuspend().execute(unknown)).isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> grant().execute(unknown)).isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> revoke().execute(unknown)).isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> new GetUserService(userRepository, views, policy)
            .execute(new GetUserQuery(unknown.userId(), admin.getId())))
            .isInstanceOf(UserNotFoundException.class);
    }

    // ---------- List and detail ----------

    @Test
    void shouldListWithTheGivenFilters() {
        UserSearchCriteria expected = new UserSearchCriteria(Optional.of("jane"), Optional.of(UserStatus.ACTIVE), true);
        when(userRepository.findPage(expected, 1, 20)).thenReturn(List.of(jane));
        when(userRepository.count(expected)).thenReturn(21L);

        ListUsersResult result = new ListUsersService(userRepository, policy).execute(new ListUsersQuery(
            admin.getId(), Optional.of("  jane "), Optional.of(UserStatus.ACTIVE), true, 1, 20));

        assertThat(result.items()).extracting(item -> item.email()).containsExactly("jane@acme.com");
        assertThat(result.totalElements()).isEqualTo(21);
        assertThat(result.totalPages()).isEqualTo(2);
    }

    @Test
    void shouldShowTheOrganizationsOfTheUser() {
        Organization acme = Organization.create("Acme", CREATED_AT);
        OrganizationMembership membership = OrganizationMembership.create(
            acme.getId(), jane.getId(), OrganizationRole.ADMIN, CREATED_AT);
        when(membershipRepository.findByUserId(jane.getId())).thenReturn(List.of(membership));
        when(organizationRepository.findAllByIds(List.of(acme.getId()))).thenReturn(List.of(acme));

        UserDetailView detail = new GetUserService(userRepository, views, policy)
            .execute(new GetUserQuery(jane.getId(), admin.getId()));

        assertThat(detail.summary().email()).isEqualTo("jane@acme.com");
        assertThat(detail.memberships()).singleElement().satisfies(m -> {
            assertThat(m.organizationName()).isEqualTo("Acme");
            assertThat(m.role()).isEqualTo(OrganizationRole.ADMIN);
            assertThat(m.organizationId()).isEqualTo(acme.getId().value());
        });
    }

    // ---------- Suspend / unsuspend ----------

    @Test
    void shouldSuspendNotifyAndAudit() {
        UserDetailView detail = suspend().execute(on(jane));

        assertThat(detail.summary().status()).isEqualTo(UserStatus.SUSPENDED);
        verify(userRepository).save(jane);
        assertNotified(jane, AuditAction.USER_SUSPENDED, EmailTemplate.ACCOUNT_SUSPENDED);
    }

    @Test
    void shouldSuspendAnotherAdministratorWhileAnotherOneRemains() {
        suspend().execute(on(otherAdmin));

        assertThat(otherAdmin.isSuspended()).isTrue();
        assertNotified(otherAdmin, AuditAction.USER_SUSPENDED, EmailTemplate.ACCOUNT_SUSPENDED);
    }

    @Test
    void shouldWriteNothingWhenAlreadySuspended() {
        jane.suspend(CREATED_AT);

        suspend().execute(on(jane));

        assertNothingWritten();
    }

    @Test
    void shouldRefuseToSuspendYourselfOrAClosedAccount() {
        assertThatThrownBy(() -> suspend().execute(on(admin)))
            .isInstanceOfSatisfying(PlatformAdminRuleViolationException.class,
                exception -> assertThat(exception.getReason()).isEqualTo(Reason.SELF_ACTION));

        jane.deactivate(CREATED_AT);
        assertThatThrownBy(() -> suspend().execute(on(jane)))
            .isInstanceOfSatisfying(PlatformAdminRuleViolationException.class,
                exception -> assertThat(exception.getReason()).isEqualTo(Reason.ACCOUNT_NOT_ACTIVE));
        assertNothingWritten();
    }

    @Test
    void shouldUnsuspendNotifyAndAuditOnlyASuspendedAccount() {
        unsuspend().execute(on(jane));
        assertNothingWritten();

        jane.suspend(CREATED_AT);
        UserDetailView detail = unsuspend().execute(on(jane));

        assertThat(detail.summary().status()).isEqualTo(UserStatus.ACTIVE);
        assertNotified(jane, AuditAction.USER_UNSUSPENDED, EmailTemplate.ACCOUNT_REACTIVATED);
    }

    // ---------- Platform administrator role ----------

    @Test
    void shouldGrantTheRoleNotifyAndAudit() {
        UserDetailView detail = grant().execute(on(jane));

        assertThat(detail.summary().platformAdmin()).isTrue();
        verify(userRepository).save(jane);
        assertNotified(jane, AuditAction.PLATFORM_ADMIN_GRANTED, EmailTemplate.PLATFORM_ADMIN_GRANTED);
    }

    @Test
    void shouldWriteNothingWhenAlreadyAdministrator() {
        grant().execute(on(otherAdmin));

        assertNothingWritten();
    }

    @Test
    void shouldRefuseToGrantTheRoleToASuspendedAccount() {
        jane.suspend(CREATED_AT);

        assertThatThrownBy(() -> grant().execute(on(jane)))
            .isInstanceOfSatisfying(PlatformAdminRuleViolationException.class,
                exception -> assertThat(exception.getReason()).isEqualTo(Reason.ACCOUNT_NOT_ACTIVE));
        assertNothingWritten();
    }

    @Test
    void shouldRevokeTheRoleNotifyAndAudit() {
        UserDetailView detail = revoke().execute(on(otherAdmin));

        assertThat(detail.summary().platformAdmin()).isFalse();
        assertNotified(otherAdmin, AuditAction.PLATFORM_ADMIN_REVOKED, EmailTemplate.PLATFORM_ADMIN_REVOKED);
    }

    @Test
    void shouldRefuseToRevokeYourOwnRoleAndIgnoreANonAdministrator() {
        assertThatThrownBy(() -> revoke().execute(on(admin)))
            .isInstanceOfSatisfying(PlatformAdminRuleViolationException.class,
                exception -> assertThat(exception.getReason()).isEqualTo(Reason.SELF_ACTION));

        revoke().execute(on(jane));

        assertNothingWritten();
    }

    // ---------- Audit log ----------

    private static ListAuditEventsQuery auditQuery(User requester) {
        return new ListAuditEventsQuery(requester.getId(), Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(), 0, 50);
    }

    @Test
    void shouldListAuditEventsWithActorAndTargetEmails() {
        AuditEvent suspended = AuditEvent.record(NOW, admin.getId(), AuditAction.USER_SUSPENDED,
            AuditTargetType.USER, jane.getId().value().toString(), Map.of());
        AuditEvent locked = AuditEvent.record(NOW, null, AuditAction.LOGIN_LOCKED,
            AuditTargetType.LOGIN, "jane@acme.com", Map.of("keyType", "ACCOUNT"));
        when(auditEventRepository.findPage(eq(AuditEventCriteria.none()), eq(0), anyInt()))
            .thenReturn(List.of(suspended, locked));
        when(auditEventRepository.count(AuditEventCriteria.none())).thenReturn(2L);
        when(userRepository.findAllByIds(any())).thenReturn(List.of(admin, jane));

        List<AuditEventView> items = new ListAuditEventsService(auditEventRepository, userRepository, policy)
            .execute(auditQuery(admin)).items();

        assertThat(items.get(0).actorEmail()).isEqualTo("admin@acme.com");
        assertThat(items.get(0).targetEmail()).isEqualTo("jane@acme.com");
        assertThat(items.get(1).actorId()).isNull();
        assertThat(items.get(1).targetEmail()).isNull();
        assertThat(items.get(1).details()).containsEntry("keyType", "ACCOUNT");
    }
}
