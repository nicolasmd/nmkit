package com.aiplatform.middleware.domain.invitation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;

class OrganizationInvitationTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Duration VALIDITY = Duration.ofDays(7);

    private OrganizationInvitation invitation;
    private UserId inviter;

    @BeforeEach
    void setUp() {
        inviter = UserId.generate();
        invitation = OrganizationInvitation.issue(
            OrganizationId.generate(), new Email("Jane@Acme.com"), OrganizationRole.MEMBER,
            inviter, "raw-token", NOW, VALIDITY);
    }

    @Test
    void shouldIssuePendingInvitationStoringOnlyTheTokenHash() {
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
        assertThat(invitation.getEmail().value()).isEqualTo("jane@acme.com");
        assertThat(invitation.getTokenHash()).isEqualTo(SecretTokens.hashOf("raw-token")).isNotEqualTo("raw-token");
        assertThat(invitation.getExpiresAt()).isEqualTo(NOW.plus(VALIDITY));
        assertThat(invitation.getInvitedBy()).isEqualTo(inviter);
        assertThat(invitation.getAcceptedBy()).isEmpty();
    }

    @Test
    void shouldExpireAtExpiryDate() {
        assertThat(invitation.isExpired(NOW.plus(VALIDITY).minusSeconds(1))).isFalse();
        assertThat(invitation.isExpired(NOW.plus(VALIDITY))).isTrue();
    }

    @Test
    void shouldAcceptPendingInvitation() {
        UserId user = UserId.generate();
        Instant later = NOW.plusSeconds(60);

        invitation.accept(user, later);

        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(invitation.getAcceptedBy()).contains(user);
        assertThat(invitation.getUpdatedAt()).isEqualTo(later);
        // An accepted invitation is no longer "expired": it is done
        assertThat(invitation.isExpired(NOW.plus(VALIDITY))).isFalse();
    }

    @Test
    void shouldRefuseToAcceptExpiredInvitation() {
        assertThatIllegalStateException()
            .isThrownBy(() -> invitation.accept(UserId.generate(), NOW.plus(VALIDITY)));
        assertThat(invitation.isPending()).isTrue();
    }

    @Test
    void shouldRefuseToAcceptTwice() {
        invitation.accept(UserId.generate(), NOW);

        assertThatIllegalStateException().isThrownBy(() -> invitation.accept(UserId.generate(), NOW));
    }

    @Test
    void shouldRevokeOnlyPendingInvitation() {
        assertThat(invitation.revoke(NOW)).isTrue();
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.REVOKED);
        assertThat(invitation.revoke(NOW)).isFalse();
        assertThatIllegalStateException().isThrownBy(() -> invitation.accept(UserId.generate(), NOW));
    }

    @Test
    void shouldNotRevokeAcceptedInvitation() {
        invitation.accept(UserId.generate(), NOW);

        assertThat(invitation.revoke(NOW)).isFalse();
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
    }

    @Test
    void shouldRejectInconsistentReconstitution() {
        assertThatIllegalArgumentException().isThrownBy(() -> OrganizationInvitation.reconstitute(
            OrganizationInvitationId.generate(), OrganizationId.generate(), new Email("a@b.com"),
            OrganizationRole.MEMBER, "hash", inviter, InvitationStatus.ACCEPTED, null,
            NOW, NOW.plus(VALIDITY), NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> OrganizationInvitation.reconstitute(
            OrganizationInvitationId.generate(), OrganizationId.generate(), new Email("a@b.com"),
            OrganizationRole.MEMBER, "hash", inviter, InvitationStatus.PENDING, null,
            NOW, NOW, NOW));
    }
}
