package com.aiplatform.middleware.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Account flows through the real endpoints (register, login with a session
 * cookie...), for the account security integration tests.
 */
public final class AccountTestClient {

    public static final String PASSWORD = "MySecurePassword123";

    private final MockMvc mockMvc;

    public AccountTestClient(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    public static String uniqueEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    /** A fresh client IP address, so that tests do not share the per-IP login counter. */
    public static String uniqueIp() {
        UUID random = UUID.randomUUID();
        return "10." + Math.floorMod(random.getMostSignificantBits(), 256)
            + "." + Math.floorMod(random.getLeastSignificantBits(), 256)
            + "." + Math.floorMod(random.hashCode(), 256);
    }

    public static RequestPostProcessor fromIp(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    public void register(String email) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "email": "%s", "firstName": "Jane", "lastName": "Doe", "password": "%s" }
                    """.formatted(email, PASSWORD)))
            .andExpect(status().isCreated());
    }

    public ResultActions login(String email, String password, String ip) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
            .with(csrf())
            .with(fromIp(ip))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "email": "%s", "password": "%s" }
                """.formatted(email, password)));
    }

    /** Logs in and returns the authenticated session. */
    public MockHttpSession loginSession(String email, String password) throws Exception {
        MvcResult result = login(email, password, uniqueIp())
            .andExpect(status().isOk())
            .andReturn();
        return sessionOf(result);
    }

    public static MockHttpSession sessionOf(MvcResult result) {
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    public ResultActions me(MockHttpSession session) throws Exception {
        return mockMvc.perform(get("/api/auth/me").session(session));
    }
}
