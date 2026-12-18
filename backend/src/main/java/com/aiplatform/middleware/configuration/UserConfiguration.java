package com.aiplatform.middleware.configuration;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.application.port.in.user.changepassword.ChangePasswordUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.in.user.emailpreferences.UpdateEmailPreferencesUseCase;
import com.aiplatform.middleware.application.port.in.user.getcurrent.GetCurrentUserUseCase;
import com.aiplatform.middleware.application.port.in.user.unsubscribe.UnsubscribeFromMarketingEmailsUseCase;
import com.aiplatform.middleware.application.port.in.user.update.UpdateUserUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UnsubscribeTokenSigner;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.user.ChangePasswordService;
import com.aiplatform.middleware.application.service.user.CreateUserService;
import com.aiplatform.middleware.application.service.user.EmailVerificationIssuer;
import com.aiplatform.middleware.application.service.user.GetCurrentUserService;
import com.aiplatform.middleware.application.service.user.UnsubscribeFromMarketingEmailsService;
import com.aiplatform.middleware.application.service.user.UpdateEmailPreferencesService;
import com.aiplatform.middleware.application.service.user.UpdateUserService;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalChangePassword;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalCreateUser;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalUnsubscribeFromMarketingEmails;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalUpdateEmailPreferences;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalUpdateUser;

/**
 * User account and profile: registration, profile, password change and
 * marketing email preferences. Writes get a {@code @Primary} transactional
 * wrapper.
 */
@Configuration
public class UserConfiguration {

    @Bean
    public CreateUserService createUserService(
        UserRepository userRepository,
        UserCredentialRepository userCredentialRepository,
        PasswordHasher passwordHasher,
        EmailVerificationIssuer emailVerificationIssuer,
        Clock clock
    ) {
        return new CreateUserService(
            userRepository,
            userCredentialRepository,
            passwordHasher,
            emailVerificationIssuer,
            clock
        );
    }

    @Bean
    @Primary
    public CreateUserUseCase createUserUseCase(
        CreateUserService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalCreateUser(
            service,
            transactionTemplate
        );
    }

    @Bean
    public GetCurrentUserUseCase getCurrentUserUseCase(
        UserRepository userRepository
    ) {
        return new GetCurrentUserService(
            userRepository
        );
    }

    @Bean
    public UpdateUserService updateUserService(
        UserRepository userRepository,
        Clock clock
    ) {
        return new UpdateUserService(
            userRepository,
            clock
        );
    }

    @Bean
    @Primary
    public UpdateUserUseCase updateUserUseCase(
        UpdateUserService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalUpdateUser(
            service,
            transactionTemplate
        );
    }

    @Bean
    public ChangePasswordService changePasswordService(
        UserRepository userRepository,
        UserCredentialRepository userCredentialRepository,
        PasswordHasher passwordHasher,
        PasswordResetTokenRepository passwordResetTokenRepository,
        EmailOutbox emailOutbox,
        Clock clock,
        AuditLog auditLog
    ) {
        return new ChangePasswordService(
            userRepository,
            userCredentialRepository,
            passwordHasher,
            passwordResetTokenRepository,
            emailOutbox,
            clock,
            auditLog
        );
    }

    @Bean
    @Primary
    public ChangePasswordUseCase changePasswordUseCase(
        ChangePasswordService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalChangePassword(
            service,
            transactionTemplate
        );
    }

    // ---------- Marketing email preferences ----------

    @Bean
    public UnsubscribeFromMarketingEmailsService unsubscribeFromMarketingEmailsService(
        UnsubscribeTokenSigner unsubscribeTokenSigner,
        UserRepository userRepository,
        Clock clock
    ) {
        return new UnsubscribeFromMarketingEmailsService(unsubscribeTokenSigner, userRepository, clock);
    }

    @Bean
    @Primary
    public UnsubscribeFromMarketingEmailsUseCase unsubscribeFromMarketingEmailsUseCase(
        UnsubscribeFromMarketingEmailsService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalUnsubscribeFromMarketingEmails(service, transactionTemplate);
    }

    @Bean
    public UpdateEmailPreferencesService updateEmailPreferencesService(
        UserRepository userRepository,
        Clock clock
    ) {
        return new UpdateEmailPreferencesService(userRepository, clock);
    }

    @Bean
    @Primary
    public UpdateEmailPreferencesUseCase updateEmailPreferencesUseCase(
        UpdateEmailPreferencesService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalUpdateEmailPreferences(service, transactionTemplate);
    }
}
