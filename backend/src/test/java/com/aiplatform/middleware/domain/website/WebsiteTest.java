package com.aiplatform.middleware.domain.website;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.organization.OrganizationId;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebsiteTest {
    
    private OrganizationId organizationId;
    private WebsiteUrl url;
    private Instant now;

    @BeforeEach
    void setUp() {
        this.organizationId =
            new OrganizationId(UUID.randomUUID());
        this.url = new WebsiteUrl("https://acme.com");
        this.now = Instant.parse("2026-01-01T10:00:00Z");
    }

    @Test
    void shouldCreateActiveWebsite() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        assertThat(website.getId()).isNotNull();
        assertThat(website.getName()).isEqualTo("Acme");
        assertThat(website.getUrl()).isEqualTo(this.url);
        assertThat(website.getCmsType()).isEqualTo(CmsType.SYLIUS);
        assertThat(website.getStatus())
            .isEqualTo(WebsiteStatus.ACTIVE);
        assertThat(website.getOrganizationId())
            .isEqualTo(this.organizationId);
        assertThat(website.isActive()).isTrue();
    }

    @Test
    void shouldRejectBlankName() {
        assertThatThrownBy(() -> Website.create(
                this.organizationId,
                "   ",
                this.url,
                CmsType.SYLIUS,
                this.now
            ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("name");
    }

    @Test
    void shouldRejectNullUrl() {
        assertThatNullPointerException()
            .isThrownBy(() -> Website.create(
                this.organizationId,
                "Acme",
                null,
                CmsType.SYLIUS,
                this.now
            ))
            .withMessageContaining("URL");
    }

    @Test
    void shouldRejectNullCmsType() {
        assertThatNullPointerException()
            .isThrownBy(() -> Website.create(
                this.organizationId,
                "Acme",
                this.url,
                null,
                this.now
            ))
            .withMessageContaining("CMS");
    }

    @Test
    void shouldTrimNameWhenCreatingWebsite() {
        Website website =
            Website.create(
                this.organizationId,
                " Acme ",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        assertThat(website.getName()).isEqualTo("Acme");
    }

    @Test
    void shouldRenameWebsite() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        website.rename("New Acme", this.now);

        assertThat(website.getName()).isEqualTo("New Acme");
    }

    @Test
    void shouldNotChangeNameWhenNewNameIsIdentical() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        website.rename("  Acme  ", now);

        assertThat(website.getName()).isEqualTo("Acme");
    }

    @Test
    void shouldChangeUrl() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );
        Instant later = this.now.plusSeconds(60);
        WebsiteUrl newUrl = new WebsiteUrl("https://new-acme.com");

        website.changeUrl(newUrl, later);

        assertThat(website.getUrl()).isEqualTo(newUrl);
        assertThat(website.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldNotUpdateWhenNewUrlIsIdentical() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        website.changeUrl(
            new WebsiteUrl("https://ACME.com"),
            this.now.plusSeconds(60)
        );

        assertThat(website.getUrl()).isEqualTo(this.url);
        assertThat(website.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullUrlWhenChangingUrl() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        assertThatNullPointerException()
            .isThrownBy(() -> website.changeUrl(null, this.now))
            .withMessageContaining("URL");
    }

    @Test
    void shouldChangeCmsType() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );
        Instant later = this.now.plusSeconds(60);

        website.changeCmsType(CmsType.MAGENTO, later);

        assertThat(website.getCmsType()).isEqualTo(CmsType.MAGENTO);
        assertThat(website.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldNotUpdateWhenNewCmsTypeIsIdentical() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        website.changeCmsType(CmsType.SYLIUS, this.now.plusSeconds(60));

        assertThat(website.getCmsType()).isEqualTo(CmsType.SYLIUS);
        assertThat(website.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullCmsTypeWhenChangingCmsType() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        assertThatNullPointerException()
            .isThrownBy(() -> website.changeCmsType(null, this.now))
            .withMessageContaining("CMS");
    }

    @Test
    void shouldDeactivateWebsite() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        website.deactivate(now);

        assertThat(website.getStatus())
            .isEqualTo(WebsiteStatus.INACTIVE);
        assertThat(website.isActive()).isFalse();
    }

    @Test
    void shouldNotFailWhenDeactivatingInactiveWebsite() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        website.deactivate(now);
        website.deactivate(now);

        assertThat(website.getStatus())
            .isEqualTo(WebsiteStatus.INACTIVE);
    }

    @Test
    void shouldActivateWebsite() {
        Website website =
            Website.create(
                this.organizationId,
                "Acme",
                this.url,
                CmsType.SYLIUS,
                this.now
            );

        website.deactivate(now);
        website.activate(now);

        assertThat(website.getStatus())
            .isEqualTo(WebsiteStatus.ACTIVE);
        assertThat(website.isActive()).isTrue();
    }
}
