package com.aiplatform.middleware.application.service.user;

import com.aiplatform.middleware.application.port.in.user.getcurrent.GetCurrentUserQuery;
import com.aiplatform.middleware.application.port.in.user.getcurrent.GetCurrentUserResult;
import com.aiplatform.middleware.application.port.in.user.getcurrent.GetCurrentUserUseCase;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.User;

public class GetCurrentUserService implements GetCurrentUserUseCase {

    private final UserRepository userRepository;

    public GetCurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public GetCurrentUserResult execute(GetCurrentUserQuery query) {
        User user = this.userRepository.findById(query.userId())
            .orElseThrow(() -> new UserNotFoundException(query.userId()));

        return GetCurrentUserResult.from(user);
    }
}