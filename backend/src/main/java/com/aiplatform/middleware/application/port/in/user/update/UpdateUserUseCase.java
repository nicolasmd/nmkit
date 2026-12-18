package com.aiplatform.middleware.application.port.in.user.update;

public interface UpdateUserUseCase {

    UpdateUserResult execute(UpdateUserCommand command);
}
