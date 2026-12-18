package com.aiplatform.middleware.domain.user;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


class UserTest {

    private Instant now;
    private Email userEmail;
    private String firstName;
    private String lastName;

    @BeforeEach
    void setUp() {
        this.userEmail = new Email("john@acme.com");
        this.now = Instant.parse("2026-01-01T10:00:00Z");
        this.firstName = "John";
        this.lastName = "Doe";
    }

    @Test
    void shouldCreateActiveUser() {
        User user = User.create(userEmail, this.firstName, this.lastName, this.now);

        assertThat(user.getId()).isNotNull();
        assertThat(user.getEmail()).isEqualTo(this.userEmail);
        assertThat(user.getFirstName()).isEqualTo(this.firstName);
        assertThat(user.getLastName()).isEqualTo(this.lastName);
        assertThat(user.getStatus())
            .isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getCreatedAt()).isNotNull();
        assertThat(user.getUpdatedAt()).isNotNull();
        assertThat(user.getCreatedAt()).isEqualTo(user.getUpdatedAt());
        assertThat(user.isActive()).isTrue();
    }

    @Test
    void shouldRejectNullId() {
        assertThatNullPointerException()
            .isThrownBy(() -> new UserId(null));
    }

    @Test
    void shouldRejectNullFirstName() {
        assertThatNullPointerException()
            .isThrownBy(() -> User.create(userEmail, null, this.lastName, this.now));
    }

    @Test
    void shouldRejectNullLastName() {
        assertThatNullPointerException()
            .isThrownBy(() -> User.create(userEmail, this.firstName, null, this.now));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankFirstName(String blankFirstName) {
        assertThatThrownBy(() -> User.create(userEmail, blankFirstName, this.lastName, this.now))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankLastName(String blankLastName) {
        assertThatThrownBy(() -> User.create(userEmail, this.firstName, blankLastName, this.now))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldDeactivateUser() {
        User user = User.create(userEmail, this.firstName, this.lastName, this.now);

        user.deactivate(now);

        assertThat(user.getStatus())
            .isEqualTo(UserStatus.INACTIVE);
        assertThat(user.isActive()).isFalse();
    }

    @Test
    void shouldNotFailWhenDeactivatingInactiveUser() {
        User user = User.create(userEmail, this.firstName, this.lastName, this.now);

        user.deactivate(now);
        user.deactivate(now);

        assertThat(user.getStatus())
            .isEqualTo(UserStatus.INACTIVE);
    }

    @Test
    void shouldReactivateUser() {
        User user = User.create(userEmail, this.firstName, this.lastName, this.now);

        user.deactivate(now);
        user.reactivate(now);

        assertThat(user.getStatus())
            .isEqualTo(UserStatus.ACTIVE);
        assertThat(user.isActive()).isTrue();
    }

    @Test
    void shouldRenameUser() {
        User user = User.create(userEmail, this.firstName, this.lastName, this.now);

        user.rename("Alice", "Bob", this.now);

        assertThat(user.getFirstName()).isEqualTo("Alice");
        assertThat(user.getLastName()).isEqualTo("Bob");
    }

    @Test
    void shouldUpdateUpdatedAtWhenRenaming() {
        User user = User.create(userEmail, this.firstName, this.lastName, this.now);
        Instant later = this.now.plusSeconds(60);

        user.rename("Alice", "Bob", later);

        assertThat(user.getUpdatedAt()).isEqualTo(later);
        assertThat(user.getCreatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldNotUpdateUpdatedAtWhenNamesAreIdenticalAfterNormalization() {
        User user = User.create(userEmail, this.firstName, this.lastName, this.now);

        user.rename(" John ", " Doe ", this.now.plusSeconds(60));

        assertThat(user.getFirstName()).isEqualTo(this.firstName);
        assertThat(user.getLastName()).isEqualTo(this.lastName);
        assertThat(user.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullNowWhenRenaming() {
        User user = User.create(userEmail, this.firstName, this.lastName, this.now);

        assertThatNullPointerException()
            .isThrownBy(() -> user.rename("Alice", "Bob", null));
    }

    @Test
    void shouldTrimLastNameAndFirstName() {
        User user = User.create(userEmail, " John ", " Doe ", this.now);
        assertThat(user.getFirstName()).isEqualTo("John");
        assertThat(user.getLastName()).isEqualTo("Doe");

        user.rename(" Alice ", " Bob ", this.now);

        assertThat(user.getFirstName()).isEqualTo("Alice");
        assertThat(user.getLastName()).isEqualTo("Bob");
    }

    // ---------- Platform role ----------

    @Test
    void shouldCreateUserWithoutPlatformRole() {
        User user = User.create(userEmail, firstName, lastName, now);

        assertThat(user.getPlatformRole()).isEmpty();
        assertThat(user.isPlatformAdmin()).isFalse();
    }

    @Test
    void shouldGrantPlatformRole() {
        User user = User.create(userEmail, firstName, lastName, now);
        Instant later = now.plusSeconds(60);

        boolean changed = user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, later);

        assertThat(changed).isTrue();
        assertThat(user.getPlatformRole()).contains(PlatformRole.PLATFORM_ADMIN);
        assertThat(user.isPlatformAdmin()).isTrue();
        assertThat(user.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldNotChangeAnythingWhenPlatformRoleAlreadyGranted() {
        User user = User.create(userEmail, firstName, lastName, now);
        user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, now);

        boolean changed = user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, now.plusSeconds(60));

        assertThat(changed).isFalse();
        assertThat(user.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    void shouldRejectNullPlatformRole() {
        User user = User.create(userEmail, firstName, lastName, now);

        assertThatNullPointerException()
            .isThrownBy(() -> user.grantPlatformRole(null, now));
    }

    @Test
    void shouldRevokePlatformRole() {
        User user = User.create(userEmail, firstName, lastName, now);
        user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, now);
        Instant later = now.plusSeconds(60);

        boolean changed = user.revokePlatformRole(later);

        assertThat(changed).isTrue();
        assertThat(user.getPlatformRole()).isEmpty();
        assertThat(user.isPlatformAdmin()).isFalse();
        assertThat(user.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldNotChangeAnythingWhenRevokingMissingPlatformRole() {
        User user = User.create(userEmail, firstName, lastName, now);

        boolean changed = user.revokePlatformRole(now.plusSeconds(60));

        assertThat(changed).isFalse();
        assertThat(user.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    void shouldCreateUserWithUnverifiedEmail() {
        User user = User.create(userEmail, firstName, lastName, now);

        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.getEmailVerifiedAt()).isEmpty();
    }

    @Test
    void shouldVerifyEmail() {
        User user = User.create(userEmail, firstName, lastName, now);
        Instant later = now.plusSeconds(60);

        boolean changed = user.verifyEmail(later);

        assertThat(changed).isTrue();
        assertThat(user.isEmailVerified()).isTrue();
        assertThat(user.getEmailVerifiedAt()).contains(later);
        assertThat(user.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldKeepFirstVerificationDateWhenVerifyingAgain() {
        User user = User.create(userEmail, firstName, lastName, now);
        Instant first = now.plusSeconds(60);
        user.verifyEmail(first);

        boolean changed = user.verifyEmail(now.plusSeconds(120));

        assertThat(changed).isFalse();
        assertThat(user.getEmailVerifiedAt()).contains(first);
        assertThat(user.getUpdatedAt()).isEqualTo(first);
    }

    @Test
    void shouldReconstituteVerifiedUser() {
        User user = User.reconstitute(
            UserId.generate(), userEmail, firstName, lastName,
            UserStatus.ACTIVE, null, now, null, now, now
        );

        assertThat(user.isEmailVerified()).isTrue();
        assertThat(user.getEmailVerifiedAt()).contains(now);
    }

    // ---------- Marketing emails (opt-out) ----------

    @Test
    void shouldAcceptMarketingEmailsByDefault() {
        User user = User.create(userEmail, firstName, lastName, now);

        assertThat(user.acceptsMarketingEmails()).isTrue();
        assertThat(user.getMarketingEmailsUnsubscribedAt()).isEmpty();
    }

    @Test
    void shouldUnsubscribeFromMarketingEmails() {
        User user = User.create(userEmail, firstName, lastName, now);
        Instant later = now.plusSeconds(60);

        boolean changed = user.unsubscribeFromMarketingEmails(later);

        assertThat(changed).isTrue();
        assertThat(user.acceptsMarketingEmails()).isFalse();
        assertThat(user.getMarketingEmailsUnsubscribedAt()).contains(later);
        assertThat(user.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldKeepFirstUnsubscribeDateWhenUnsubscribingTwice() {
        User user = User.create(userEmail, firstName, lastName, now);
        Instant first = now.plusSeconds(60);
        user.unsubscribeFromMarketingEmails(first);

        boolean changed = user.unsubscribeFromMarketingEmails(now.plusSeconds(120));

        assertThat(changed).isFalse();
        assertThat(user.getMarketingEmailsUnsubscribedAt()).contains(first);
        assertThat(user.getUpdatedAt()).isEqualTo(first);
    }

    @Test
    void shouldResubscribeToMarketingEmails() {
        User user = User.create(userEmail, firstName, lastName, now);
        user.unsubscribeFromMarketingEmails(now.plusSeconds(60));
        Instant later = now.plusSeconds(120);

        boolean changed = user.resubscribeToMarketingEmails(later);

        assertThat(changed).isTrue();
        assertThat(user.acceptsMarketingEmails()).isTrue();
        assertThat(user.getMarketingEmailsUnsubscribedAt()).isEmpty();
        assertThat(user.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldNotChangeAnythingWhenResubscribingWithoutUnsubscribe() {
        User user = User.create(userEmail, firstName, lastName, now);

        boolean changed = user.resubscribeToMarketingEmails(now.plusSeconds(60));

        assertThat(changed).isFalse();
        assertThat(user.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    void shouldReconstituteUnsubscribedUser() {
        User user = User.reconstitute(
            UserId.generate(), userEmail, firstName, lastName,
            UserStatus.ACTIVE, null, null, now, now, now
        );

        assertThat(user.acceptsMarketingEmails()).isFalse();
        assertThat(user.getMarketingEmailsUnsubscribedAt()).contains(now);
    }

    @Test
    void shouldChangeEmailAndMarkItVerified() {
        User user = User.create(new Email("jane@old.com"), "Jane", "Doe", Instant.parse("2026-01-01T10:00:00Z"));
        Instant later = Instant.parse("2026-02-01T10:00:00Z");

        assertThat(user.changeEmail(new Email("jane@new.com"), later)).isTrue();

        assertThat(user.getEmail()).isEqualTo(new Email("jane@new.com"));
        assertThat(user.isEmailVerified()).isTrue();
        assertThat(user.getEmailVerifiedAt()).contains(later);
        assertThat(user.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldNotChangeEmailWhenIdentical() {
        Instant created = Instant.parse("2026-01-01T10:00:00Z");
        User user = User.create(new Email("jane@old.com"), "Jane", "Doe", created);

        assertThat(user.changeEmail(new Email("JANE@old.com"), Instant.parse("2026-02-01T10:00:00Z"))).isFalse();

        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.getUpdatedAt()).isEqualTo(created);
    }

    @Test
    void shouldSuspendAnActiveAccountOnce() {
        User user = User.create(userEmail, firstName, lastName, now);
        Instant later = now.plusSeconds(60);

        assertThat(user.suspend(later)).isTrue();
        assertThat(user.getStatus()).isEqualTo(UserStatus.SUSPENDED);
        assertThat(user.isSuspended()).isTrue();
        assertThat(user.isActive()).isFalse();
        assertThat(user.getUpdatedAt()).isEqualTo(later);

        assertThat(user.suspend(later.plusSeconds(60))).isFalse();
        assertThat(user.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldUnsuspendOnlyASuspendedAccount() {
        User user = User.create(userEmail, firstName, lastName, now);
        assertThat(user.unsuspend(now.plusSeconds(10))).isFalse();
        assertThat(user.getUpdatedAt()).isEqualTo(now);

        user.suspend(now.plusSeconds(20));
        assertThat(user.unsuspend(now.plusSeconds(30))).isTrue();
        assertThat(user.isActive()).isTrue();
        assertThat(user.getUpdatedAt()).isEqualTo(now.plusSeconds(30));
    }

    @Test
    void shouldNeitherSuspendNorReopenAClosedAccount() {
        User user = User.create(userEmail, firstName, lastName, now);
        user.deactivate(now);

        assertThatThrownBy(() -> user.suspend(now)).isInstanceOf(IllegalStateException.class);
        assertThat(user.unsuspend(now)).isFalse();
        assertThat(user.getStatus()).isEqualTo(UserStatus.INACTIVE);
    }
}
