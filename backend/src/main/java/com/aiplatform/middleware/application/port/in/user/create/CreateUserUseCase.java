package com.aiplatform.middleware.application.port.in.user.create;


public interface CreateUserUseCase {
    CreateUserResult execute(
        CreateUserCommand command
    );
}