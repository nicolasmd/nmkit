package com.aiplatform.middleware.application.service.user;

import java.time.Clock;

import com.aiplatform.middleware.application.port.in.user.update.UpdateUserCommand;
import com.aiplatform.middleware.application.port.in.user.update.UpdateUserResult;
import com.aiplatform.middleware.application.port.in.user.update.UpdateUserUseCase;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.User;

public class UpdateUserService implements UpdateUserUseCase {

    private final UserRepository userRepository;
    private final Clock clock;

    public UpdateUserService(
        UserRepository userRepository,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    public UpdateUserResult execute(UpdateUserCommand command) {
        User user = userRepository.findById(command.userId())
            .orElseThrow(() -> new UserNotFoundException(command.userId()));

        user.rename(command.firstName(), command.lastName(), this.clock.instant());
        userRepository.save(user);

        return UpdateUserResult.from(user);
    }
    
}
