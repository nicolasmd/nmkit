package com.aiplatform.middleware.infrastructure.adapter.out.persistence.onboarding;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aiplatform.middleware.domain.onboarding.OnboardingEmailStatus;

public interface OnboardingEmailJpaRepository extends JpaRepository<OnboardingEmailJpaEntity, UUID> {

    List<OnboardingEmailJpaEntity> findAllByOrderByDelayDaysAscNameAscIdAsc();

    List<OnboardingEmailJpaEntity> findByStatusNotOrderByDelayDaysAscNameAscIdAsc(OnboardingEmailStatus status);

    List<OnboardingEmailJpaEntity> findByStatusOrderByDelayDaysAscNameAscIdAsc(OnboardingEmailStatus status);
}
