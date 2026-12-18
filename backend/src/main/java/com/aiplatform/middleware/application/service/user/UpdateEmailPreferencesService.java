package com.aiplatform.middleware.application.service.user;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.in.user.emailpreferences.UpdateEmailPreferencesCommand;
import com.aiplatform.middleware.application.port.in.user.emailpreferences.UpdateEmailPreferencesUseCase;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.User;

public class UpdateEmailPreferencesService implements UpdateEmailPreferencesUseCase {

    private final UserRepository userRepository;
    private final Clock clock;

    public UpdateEmailPreferencesService(UserRepository userRepository, Clock clock) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(UpdateEmailPreferencesCommand command) {
        User user = userRepository.findById(command.userId())
            .orElseThrow(() -> new UserNotFoundException(command.userId()));

        Instant now = clock.instant();
        boolean changed = command.marketingEmails()
            ? user.resubscribeToMarketingEmails(now)
            : user.unsubscribeFromMarketingEmails(now);

        if (changed) {
            userRepository.save(user);
        }
    }
}
