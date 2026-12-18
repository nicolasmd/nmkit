package com.aiplatform.middleware.infrastructure.adapter.out.persistence.onboarding;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.aiplatform.middleware.domain.onboarding.OnboardingAudience;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailStatus;

@Entity
@Table(name = "onboarding_emails")
public class OnboardingEmailJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int delayDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OnboardingAudience audience;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(nullable = false, columnDefinition = "text")
    private String bodyHtml;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OnboardingEmailStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected OnboardingEmailJpaEntity() {
    }

    OnboardingEmailJpaEntity(
        UUID id,
        String name,
        int delayDays,
        OnboardingAudience audience,
        String subject,
        String bodyHtml,
        OnboardingEmailStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = id;
        this.name = name;
        this.delayDays = delayDays;
        this.audience = audience;
        this.subject = subject;
        this.bodyHtml = bodyHtml;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public int getDelayDays() { return delayDays; }
    public OnboardingAudience getAudience() { return audience; }
    public String getSubject() { return subject; }
    public String getBodyHtml() { return bodyHtml; }
    public OnboardingEmailStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
