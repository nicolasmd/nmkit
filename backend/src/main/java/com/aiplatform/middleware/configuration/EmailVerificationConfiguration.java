package com.aiplatform.middleware.configuration;

import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.resendverification.ResendEmailVerificationUseCase;
import com.aiplatform.middleware.application.port.in.user.verifyemail.VerifyEmailUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.user.EmailVerificationIssuer;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.application.service.user.ResendEmailVerificationService;
import com.aiplatform.middleware.application.service.user.VerifyEmailService;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalResendEmailVerification;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalVerifyEmail;

/**
 * Email address verification: issuing links, checking them, resending them,
 * and the policy that requires a verified address for some actions.
 */
@Configuration
public class EmailVerificationConfiguration {

    @Bean
    public EmailVerificationIssuer emailVerificationIssuer(
        EmailVerificationTokenRepository emailVerificationTokenRepository,
        SecureTokenGenerator secureTokenGenerator,
        EmailOutbox emailOutbox,
        @Value("${app.email-verification.token-validity:24h}") Duration tokenValidity
    ) {
        return new EmailVerificationIssuer(
            emailVerificationTokenRepository,
            secureTokenGenerator,
            emailOutbox,
            tokenValidity
        );
    }

    @Bean
    public EmailVerificationPolicy emailVerificationPolicy(UserRepository userRepository) {
        return new EmailVerificationPolicy(userRepository);
    }

    @Bean
    public VerifyEmailService verifyEmailService(
        EmailVerificationTokenRepository emailVerificationTokenRepository,
        UserRepository userRepository,
        Clock clock
    ) {
        return new VerifyEmailService(emailVerificationTokenRepository, userRepository, clock);
    }

    @Bean
    @Primary
    public VerifyEmailUseCase verifyEmailUseCase(
        VerifyEmailService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalVerifyEmail(service, transactionTemplate);
    }

    @Bean
    public ResendEmailVerificationService resendEmailVerificationService(
        UserRepository userRepository,
        EmailVerificationTokenRepository emailVerificationTokenRepository,
        EmailVerificationIssuer emailVerificationIssuer,
        Clock clock,
        @Value("${app.email-verification.resend-min-interval:1m}") Duration resendMinInterval
    ) {
        return new ResendEmailVerificationService(
            userRepository,
            emailVerificationTokenRepository,
            emailVerificationIssuer,
            clock,
            resendMinInterval
        );
    }

    @Bean
    @Primary
    public ResendEmailVerificationUseCase resendEmailVerificationUseCase(
        ResendEmailVerificationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalResendEmailVerification(service, transactionTemplate);
    }
}
