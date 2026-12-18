package com.aiplatform.middleware.configuration.security;

import com.aiplatform.middleware.infrastructure.adapter.in.web.invitation.OrganizationInvitationController;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.servlet.HandlerExceptionResolver;

import jakarta.servlet.http.HttpServletResponse;

import com.aiplatform.middleware.infrastructure.adapter.in.web.security.SessionRevalidationFilter;
import com.aiplatform.middleware.infrastructure.adapter.in.web.user.AuthController;
import com.aiplatform.middleware.infrastructure.adapter.in.web.user.SessionAuthenticator;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
@EnableWebSecurity
public class UserSecurityConfiguration {

    private static final String ONE_CLICK_UNSUBSCRIBE = "/api/public/email/unsubscribe";

    @Bean
    public SecurityFilterChain userSecurityFilterChain(
        HttpSecurity http,
        SecurityContextRepository securityContextRepository,
        UserDetailsService userDetailsService,
        @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver
    ) throws Exception {

        SecurityProblemDetailHandler problemDetailHandler =
            new SecurityProblemDetailHandler(handlerExceptionResolver);

        http
            .securityContext(security -> security
                .securityContextRepository(securityContextRepository)
            )
            // Not a bean: a Filter bean would also be registered in the servlet chain
            .addFilterAfter(
                new SessionRevalidationFilter(userDetailsService),
                SecurityContextHolderFilter.class
            )
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf
                .spa()
                // One-click unsubscribe (RFC 8058): mail clients POST without
                // session or CSRF token. The signed token in the URL is the proof.
                .ignoringRequestMatchers(ONE_CLICK_UNSUBSCRIBE)
            )
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/register",
                    "/api/auth/login",
                    // The token identifies the user: the link may be opened logged out
                    "/api/auth/verify-email",
                    // Forgotten password: the user cannot log in; the token identifies them
                    AuthController.FORGOT_PASSWORD_PATH,
                    AuthController.RESET_PASSWORD_PATH,
                    // The confirmation link may be opened on another device, logged out
                    AuthController.CONFIRM_EMAIL_CHANGE_PATH,
                    // Shown before login or signup; accepting requires a session
                    OrganizationInvitationController.LOOKUP_PATH,
                    ONE_CLICK_UNSUBSCRIBE
                ).permitAll()
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/auth/csrf"
                ).permitAll()
                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs/**"
                ).permitAll()
                // Platform administration: URL guard. Admin use cases also
                // re-check the role in the database (PlatformAccessPolicy).
                .requestMatchers("/api/admin/**")
                    .hasRole(AuthenticatedUser.PLATFORM_ADMIN_ROLE)
                .anyRequest().authenticated()
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
            )
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(problemDetailHandler)
                .accessDeniedHandler(problemDetailHandler)
            )
            .logout(logout -> logout
            .logoutUrl("/api/auth/logout")
            .logoutSuccessHandler((request, response, authentication) ->
                response.setStatus(HttpServletResponse.SC_NO_CONTENT)
            )
            .invalidateHttpSession(true)
            .clearAuthentication(true)
        );

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
        UserDetailsService userDetailsService,
        PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider =
            new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy() {
        return new ChangeSessionIdAuthenticationStrategy();
    }

    @Bean
    public SessionAuthenticator sessionAuthenticator(
        UserDetailsService userDetailsService,
        SecurityContextRepository securityContextRepository,
        SessionAuthenticationStrategy sessionAuthenticationStrategy
    ) {
        return new SessionAuthenticator(
            userDetailsService,
            securityContextRepository,
            sessionAuthenticationStrategy
        );
    }
}
