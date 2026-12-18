package com.aiplatform.middleware.configuration;

import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.application.port.in.user.emailchange.confirm.ConfirmEmailChangeUseCase;
import com.aiplatform.middleware.application.port.in.user.emailchange.request.RequestEmailChangeUseCase;
import com.aiplatform.middleware.application.port.in.user.login.LoginThrottleUseCase;
import com.aiplatform.middleware.application.port.in.user.passwordreset.request.RequestPasswordResetUseCase;
import com.aiplatform.middleware.application.port.in.user.passwordreset.reset.ResetPasswordUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.security.LoginAttemptRepository;
import com.aiplatform.middleware.application.port.out.user.EmailChangeRequestRepository;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.emailchange.ConfirmEmailChangeService;
import com.aiplatform.middleware.application.service.emailchange.RequestEmailChangeService;
import com.aiplatform.middleware.application.service.passwordreset.RequestPasswordResetService;
import com.aiplatform.middleware.application.service.passwordreset.ResetPasswordService;
import com.aiplatform.middleware.application.service.security.LoginThrottleService;
import com.aiplatform.middleware.application.service.security.LoginThrottleSettings;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalConfirmEmailChange;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalLoginThrottle;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalRequestEmailChange;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalRequestPasswordReset;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalResetPassword;

/**
 * Account security: login limits, forgotten password, email change.
 * Writes get a {@code @Primary} transactional wrapper (outbox, row locks).
 * Every limit and validity comes from {@code application.properties}.
 */
@Configuration
public class AccountSecurityConfiguration {

    @Bean
    public LoginThrottleSettings loginThrottleSettings(
        @Value("${app.security.login.max-failures-per-account}") int maxFailuresPerAccount,
        @Value("${app.security.login.max-failures-per-ip}") int maxFailuresPerIp,
        @Value("${app.security.login.failure-window}") Duration failureWindow,
        @Value("${app.security.login.lock-duration}") Duration lockDuration
    ) {
        return new LoginThrottleSettings(maxFailuresPerAccount, maxFailuresPerIp, failureWindow, lockDuration);
    }

    @Bean
    public LoginThrottleService loginThrottleService(
        LoginAttemptRepository loginAttemptRepository,
        Clock clock,
        LoginThrottleSettings settings,
        AuditLog auditLog
    ) {
        return new LoginThrottleService(loginAttemptRepository, clock, settings, auditLog);
    }

    @Bean
    @Primary
    public LoginThrottleUseCase loginThrottleUseCase(
        LoginThrottleService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalLoginThrottle(service, transactionTemplate);
    }

    @Bean
    public RequestPasswordResetService requestPasswordResetService(
        UserRepository userRepository,
        PasswordResetTokenRepository tokenRepository,
        SecureTokenGenerator tokenGenerator,
        EmailOutbox emailOutbox,
        Clock clock,
        @Value("${app.password-reset.token-validity}") Duration tokenValidity,
        @Value("${app.password-reset.request-min-interval}") Duration minInterval
    ) {
        return new RequestPasswordResetService(
            userRepository, tokenRepository, tokenGenerator, emailOutbox, clock, tokenValidity, minInterval
        );
    }

    @Bean
    @Primary
    public RequestPasswordResetUseCase requestPasswordResetUseCase(
        RequestPasswordResetService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalRequestPasswordReset(service, transactionTemplate);
    }

    @Bean
    public ResetPasswordService resetPasswordService(
        PasswordResetTokenRepository tokenRepository,
        UserRepository userRepository,
        UserCredentialRepository credentialRepository,
        PasswordHasher passwordHasher,
        EmailVerificationTokenRepository emailVerificationTokenRepository,
        LoginThrottleService loginThrottleService,
        EmailOutbox emailOutbox,
        Clock clock,
        AuditLog auditLog
    ) {
        return new ResetPasswordService(
            tokenRepository, userRepository, credentialRepository, passwordHasher,
            emailVerificationTokenRepository, loginThrottleService, emailOutbox, clock, auditLog
        );
    }

    @Bean
    @Primary
    public ResetPasswordUseCase resetPasswordUseCase(
        ResetPasswordService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalResetPassword(service, transactionTemplate);
    }

    @Bean
    public RequestEmailChangeService requestEmailChangeService(
        UserRepository userRepository,
        UserCredentialRepository credentialRepository,
        PasswordHasher passwordHasher,
        EmailChangeRequestRepository requestRepository,
        SecureTokenGenerator tokenGenerator,
        EmailOutbox emailOutbox,
        Clock clock,
        @Value("${app.email-change.token-validity}") Duration tokenValidity,
        @Value("${app.email-change.request-min-interval}") Duration minInterval
    ) {
        return new RequestEmailChangeService(
            userRepository, credentialRepository, passwordHasher, requestRepository,
            tokenGenerator, emailOutbox, clock, tokenValidity, minInterval
        );
    }

    @Bean
    @Primary
    public RequestEmailChangeUseCase requestEmailChangeUseCase(
        RequestEmailChangeService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalRequestEmailChange(service, transactionTemplate);
    }

    @Bean
    public ConfirmEmailChangeService confirmEmailChangeService(
        EmailChangeRequestRepository requestRepository,
        UserRepository userRepository,
        EmailVerificationTokenRepository emailVerificationTokenRepository,
        PasswordResetTokenRepository passwordResetTokenRepository,
        EmailOutbox emailOutbox,
        Clock clock,
        AuditLog auditLog
    ) {
        return new ConfirmEmailChangeService(
            requestRepository, userRepository, emailVerificationTokenRepository,
            passwordResetTokenRepository, emailOutbox, clock, auditLog
        );
    }

    @Bean
    @Primary
    public ConfirmEmailChangeUseCase confirmEmailChangeUseCase(
        ConfirmEmailChangeService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalConfirmEmailChange(service, transactionTemplate);
    }
}
