package com.aiplatform.middleware.domain.website;

import com.aiplatform.middleware.domain.organization.OrganizationId;

import java.time.Instant;
import java.util.Objects;

public final class Website {

    private final WebsiteId id;
    private final OrganizationId organizationId;
    private WebsiteUrl url;
    private CmsType cmsType;
    private final Instant createdAt;
    private Instant updatedAt;
    private String name;
    private WebsiteStatus status;
    
    private Website(
        WebsiteId id,
        OrganizationId organizationId,
        String name,
        WebsiteUrl url,
        CmsType cmsType,
        WebsiteStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.organizationId = Objects.requireNonNull(organizationId);
        this.name = validateName(name);
        this.url = Objects.requireNonNull(
            url,
            "Website URL is required"
        );
        this.cmsType = Objects.requireNonNull(
            cmsType,
            "CMS type is required"
        );
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static Website create(
        OrganizationId organizationId,
        String name,
        WebsiteUrl url,
        CmsType cmsType,
        Instant now
    ) {
        return new Website(
            WebsiteId.generate(),
            organizationId,
            name,
            url,
            cmsType,
            WebsiteStatus.ACTIVE,
            now,
            now
        );
    }

    public void rename(String newName, Instant now) {
        Objects.requireNonNull(now);

        String validatedName = validateName(newName);

        if (this.name.equals(validatedName)) {
            return;
        }

        this.name = validatedName;
        this.updatedAt = now;
    }

    public void changeUrl(WebsiteUrl newUrl, Instant now) {
        Objects.requireNonNull(newUrl, "Website URL is required");
        Objects.requireNonNull(now);

        if (this.url.equals(newUrl)) {
            return;
        }

        this.url = newUrl;
        this.updatedAt = now;
    }

    public void changeCmsType(CmsType newCmsType, Instant now) {
        Objects.requireNonNull(
            newCmsType,
            "CMS type is required"
        );
        Objects.requireNonNull(now);

        if (this.cmsType == newCmsType) {
            return;
        }

        this.cmsType = newCmsType;
        this.updatedAt = now;
    }

    public void deactivate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == WebsiteStatus.INACTIVE) {
            return;
        }

        this.status = WebsiteStatus.INACTIVE;
        this.updatedAt = now;
    }

    public void activate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == WebsiteStatus.ACTIVE) {
            return;
        }

        this.status = WebsiteStatus.ACTIVE;
        this.updatedAt = now;
    }

    public WebsiteId getId() {
        return this.id;
    }

    public OrganizationId getOrganizationId() {
        return this.organizationId;
    }

    public String getName() {
        return this.name;
    }

    public WebsiteUrl getUrl() {
        return this.url;
    }

    public CmsType getCmsType() {
        return this.cmsType;
    }

    public WebsiteStatus getStatus() {
        return this.status;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    public boolean isActive() {
        return this.status == WebsiteStatus.ACTIVE;
    }

    private static String validateName(String name) {
        Objects.requireNonNull(
            name,
            "Website name is required"
        );

        String normalizedName = name.trim();

        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException(
                "Website name cannot be blank"
            );
        }

        return normalizedName;
    }
}