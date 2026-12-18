package com.aiplatform.middleware.application.service.user;

import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.user.InvalidUnsubscribeTokenException;
import com.aiplatform.middleware.application.port.in.user.unsubscribe.UnsubscribeFromMarketingEmailsCommand;
import com.aiplatform.middleware.application.port.in.user.unsubscribe.UnsubscribeFromMarketingEmailsUseCase;
import com.aiplatform.middleware.application.port.out.user.UnsubscribeTokenSigner;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.UserId;

public class UnsubscribeFromMarketingEmailsService implements UnsubscribeFromMarketingEmailsUseCase {

    private final UnsubscribeTokenSigner unsubscribeTokenSigner;
    private final UserRepository userRepository;
    private final Clock clock;

    public UnsubscribeFromMarketingEmailsService(
        UnsubscribeTokenSigner unsubscribeTokenSigner,
        UserRepository userRepository,
        Clock clock
    ) {
        this.unsubscribeTokenSigner = Objects.requireNonNull(unsubscribeTokenSigner);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(UnsubscribeFromMarketingEmailsCommand command) {
        UserId userId = unsubscribeTokenSigner.verify(command.token())
            .orElseThrow(InvalidUnsubscribeTokenException::new);

        // Deleted account: nothing left to unsubscribe, and no reason to say so
        userRepository.findById(userId).ifPresent(user -> {
            if (user.unsubscribeFromMarketingEmails(clock.instant())) {
                userRepository.save(user);
            }
        });
    }
}
