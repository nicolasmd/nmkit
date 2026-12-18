package com.aiplatform.middleware.application.port.in.user.getcurrent;

public interface GetCurrentUserUseCase {

    GetCurrentUserResult execute(GetCurrentUserQuery query);
}