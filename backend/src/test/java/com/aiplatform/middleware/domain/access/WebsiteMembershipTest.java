package com.aiplatform.middleware.domain.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.domain.website.WebsiteId;


public class WebsiteMembershipTest {

    private OrganizationId organizationId;
    private UserId userId;
    private WebsiteId websiteId;
    private Instant now;

    @BeforeEach
    void setUp() {
        this.organizationId = new OrganizationId(UUID.randomUUID());
        this.userId = new UserId(UUID.randomUUID());
        this.websiteId = new WebsiteId(UUID.randomUUID());
        this.now = Instant.parse("2026-01-01T10:00:00Z");
    }

    @Test 
    void shouldCreateActiveMembership() {
        WebsiteMembership membership = WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            this.userId,
            WebsiteRole.ADMIN,
            this.now
        );

        assertThat(membership.getOrganizationId()).isEqualTo(this.organizationId);
        assertThat(membership.getUserId()).isEqualTo(this.userId);
        assertThat(membership.getWebsiteId()).isEqualTo(this.websiteId);
        assertThat(membership.getRole()).isEqualTo(WebsiteRole.ADMIN);
        assertThat(membership.getCreatedAt()).isEqualTo(this.now);
        assertThat(membership.getUpdatedAt()).isEqualTo(this.now);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test 
    void shouldRejectNullOrganizationId() {
        assertThatNullPointerException()
            .isThrownBy(() -> WebsiteMembership.create(
            null,
            this.websiteId,
            this.userId,
            WebsiteRole.ADMIN,
            this.now
        ));
    }

    @Test 
    void shouldRejectNullWebsiteId() {
        assertThatNullPointerException()
            .isThrownBy(() -> WebsiteMembership.create(
            this.organizationId,
            null,
            this.userId,
            WebsiteRole.ADMIN,
            this.now
        ));
    }

    @Test 
    void shouldRejectNullUserId() {
        assertThatNullPointerException()
            .isThrownBy(() -> WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            null,
            WebsiteRole.ADMIN,
            this.now
        ));
    }

    @Test 
    void shouldRejectNullRole() {
        assertThatNullPointerException()
            .isThrownBy(() -> WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            this.userId,
            null,
            this.now
        ));
    }

    @Test 
    void shouldChangeRole() {
        WebsiteMembership membership = WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            this.userId,
            WebsiteRole.ADMIN,
            this.now
        );

        assertThat(membership.getRole()).isEqualTo(WebsiteRole.ADMIN);
        membership.changeRole(WebsiteRole.EDITOR, now);
        assertThat(membership.getRole()).isEqualTo(WebsiteRole.EDITOR);
        membership.changeRole(WebsiteRole.VIEWER, now);
        assertThat(membership.getRole()).isEqualTo(WebsiteRole.VIEWER);
    }

    @Test 
    void shouldNotChangeRoleWhenIdentical() {
        WebsiteMembership membership = WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            this.userId,
            WebsiteRole.EDITOR,
            this.now
        );

        assertThat(membership.getRole()).isEqualTo(WebsiteRole.EDITOR);
        membership.changeRole(WebsiteRole.EDITOR, now);
        assertThat(membership.getRole()).isEqualTo(WebsiteRole.EDITOR);
    }

    @Test 
    void shouldSuspendMembership() {
        WebsiteMembership membership = WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            this.userId,
            WebsiteRole.ADMIN,
            this.now
        );

        membership.suspend(now);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.SUSPENDED);
    }

    @Test 
    void shouldReactivateMembership() {
        WebsiteMembership membership = WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            this.userId,
            WebsiteRole.ADMIN,
            this.now
        );

        membership.suspend(now);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.SUSPENDED);
        membership.reactivate(now);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test 
    void shouldIdentifyAdministrator() {
        WebsiteMembership membership = WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            this.userId,
            WebsiteRole.ADMIN,
            this.now
        );

        assertThat(membership.isAdministrator()).isTrue();
    }

    @Test 
    void shouldNotIdentifySuspendedAdministrator() {
        WebsiteMembership membership = WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            this.userId,
            WebsiteRole.ADMIN,
            this.now
        );
        membership.suspend(now);
        assertThat(membership.isAdministrator()).isFalse();
    }

    @Test 
    void shouldUpdateTimestampWhenChangingRole() {
        WebsiteMembership membership = WebsiteMembership.create(
            this.organizationId,
            this.websiteId,
            this.userId,
            WebsiteRole.ADMIN,
            this.now
        );
        Instant nowUpdated = Instant.parse("2026-10-10T10:00:00Z");
        membership.changeRole(WebsiteRole.EDITOR, nowUpdated);
        assertThat(membership.getUpdatedAt()).isEqualTo(nowUpdated);
    }
}
