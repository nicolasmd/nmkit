package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.domain.user.UserStatus;

public class UserMapper {
    
    public UserJpaEntity toEntity(
        User user
    ) {
        return new UserJpaEntity(
            user.getId().value(),
            user.getEmail().value(),
            user.getFirstName(),
            user.getLastName(),
            user.getStatus().name(),
            user.getPlatformRole().map(PlatformRole::name).orElse(null),
            user.getEmailVerifiedAt().orElse(null),
            user.getMarketingEmailsUnsubscribedAt().orElse(null),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }

    public User toDomain(
        UserJpaEntity entity
    ) {
        Email email = new Email(entity.getEmail());

        return User.reconstitute(
            UserId.from(entity.getId()),
            email,
            entity.getFirstName(),
            entity.getLastName(),
            UserStatus.valueOf(entity.getStatus()),
            entity.getPlatformRole() == null ? null : PlatformRole.valueOf(entity.getPlatformRole()),
            entity.getEmailVerifiedAt(),
            entity.getMarketingEmailsUnsubscribedAt(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
