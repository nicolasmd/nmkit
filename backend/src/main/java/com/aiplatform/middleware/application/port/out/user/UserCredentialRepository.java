package com.aiplatform.middleware.application.port.out.user;

import java.util.Optional;

import com.aiplatform.middleware.domain.user.UserId;

public interface UserCredentialRepository {

    void save(UserId userId, String passwordHash);

    Optional<String> findPasswordHashByUserId(UserId userId);
}