package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import static com.aiplatform.middleware.support.AccountTestClient.PASSWORD;
import static com.aiplatform.middleware.support.AccountTestClient.uniqueEmail;
import static com.aiplatform.middleware.support.AccountTestClient.uniqueIp;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.support.AccountTestClient;

/**
 * Failed login limits with the default properties: 5 failures per email or
 * 20 per IP address within 15 minutes lock it for 15 minutes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class LoginThrottleIntegrationTest {

    private static final String WRONG_PASSWORD = "WrongPassword123";

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AccountTestClient client;
    private String email;

    @BeforeEach
    void setUp() throws Exception {
        client = new AccountTestClient(mockMvc);
        email = uniqueEmail();
        client.register(email);
    }

    @Test
    void shouldLockTheEmailAfterFiveFailuresEvenForTheRightPassword() throws Exception {
        failLogins(email, 5);

        client.login(email, PASSWORD, uniqueIp())
            .andExpect(status().isTooManyRequests())
            .andExpect(header().string("Retry-After", "900"))
            .andExpect(jsonPath("$.title").value("Too many login attempts"))
            .andExpect(jsonPath("$.retryAfterSeconds").value(900));
    }

    @Test
    void shouldLockAnUnknownEmailTheSameWay() throws Exception {
        String unknown = uniqueEmail();
        failLogins(unknown, 5);

        client.login(unknown, PASSWORD, uniqueIp())
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.title").value("Too many login attempts"));
    }

    @Test
    void shouldLockTheIpAddressAcrossEmails() throws Exception {
        String ip = uniqueIp();
        for (int i = 0; i < 20; i++) {
            client.login(uniqueEmail(), WRONG_PASSWORD, ip).andExpect(status().isUnauthorized());
        }

        client.login(email, PASSWORD, ip).andExpect(status().isTooManyRequests());
        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isOk());
    }

    @Test
    void shouldAllowLoginAgainOnceTheLockHasExpired() throws Exception {
        failLogins(email, 5);
        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isTooManyRequests());

        jdbcTemplate.update(
            "UPDATE login_attempts SET locked_until = now() - interval '1 second' WHERE key_value = ?", email);

        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isOk());
    }

    @Test
    void shouldForgetTheFailuresOfTheEmailAfterASuccessfulLogin() throws Exception {
        failLogins(email, 4);
        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isOk());

        failLogins(email, 4);

        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isOk());
    }

    @Test
    void shouldNotCountTheFailuresOfAnotherEmailAgainstThisOne() throws Exception {
        failLogins(uniqueEmail(), 5);

        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isOk());
    }

    /** Each failure from its own IP address: only the email counter grows. */
    private void failLogins(String targetEmail, int count) throws Exception {
        for (int i = 0; i < count; i++) {
            client.login(targetEmail, WRONG_PASSWORD, uniqueIp()).andExpect(status().isUnauthorized());
        }
    }
}
