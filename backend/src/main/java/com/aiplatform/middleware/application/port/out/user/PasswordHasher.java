package com.aiplatform.middleware.application.port.out.user;

public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String hash);
}