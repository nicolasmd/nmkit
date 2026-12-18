package com.aiplatform.middleware.application.port.in.user.create;

public record CreateUserCommand(
    String email,
    String firstName,
    String lastName,
    String password
) {
}