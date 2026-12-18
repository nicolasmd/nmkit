package com.aiplatform.middleware.configuration.openapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class OpenApiDocumentationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Container
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");

    @Test
    void shouldExposeAnnotatedApiDocsAnonymously() throws Exception {
        mockMvc.perform(get("/v3/api-docs/public"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("AI Agents Platform API"))
            .andExpect(jsonPath("$.paths['/api/auth/register'].post.summary")
                .value("Register a new user"))
            .andExpect(jsonPath("$.paths['/api/auth/register'].post.responses['409']").exists())
            .andExpect(jsonPath("$.paths['/api/auth/login'].post.responses['401']").exists())
            .andExpect(jsonPath("$.paths['/api/auth/csrf'].get.parameters").doesNotExist())
            .andExpect(jsonPath("$.components.schemas.CreateUserRequest.properties.password.format")
                .value("password"))
            .andExpect(jsonPath("$.paths['/api/auth/logout'].post.summary").value("Log out"))
            .andExpect(jsonPath("$.paths['/api/auth/logout'].post.tags[0]").value("Authentication"))
            .andExpect(jsonPath("$.paths['/api/auth/logout'].post.responses['204']").exists())
            .andExpect(jsonPath("$.paths['/api/auth/logout'].post.responses['403'].content['application/problem+json'].schema['$ref']")
                .value("#/components/schemas/ProblemDetail"))
            .andExpect(jsonPath("$.components.schemas.ProblemDetail").exists())
            .andExpect(jsonPath("$.paths['/api/admin/organizations']").doesNotExist());
    }

    @Test
    void shouldExposeAdminDocumentationInSeparateGroup() throws Exception {
        mockMvc.perform(get("/v3/api-docs/admin"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("AI Agents Platform API"))
            .andExpect(jsonPath("$.paths['/api/admin/organizations'].get.summary").value("List all organizations"))
            .andExpect(jsonPath("$.paths['/api/admin/organizations/{organizationId}/suspend'].post").exists())
            .andExpect(jsonPath("$.paths['/api/auth/login']").doesNotExist());
    }

    @Test
    void shouldListPublicAndAdminGroupsInSwaggerUi() throws Exception {
        mockMvc.perform(get("/v3/api-docs/swagger-config"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.urls[*].url").value(org.hamcrest.Matchers.hasItems("/v3/api-docs/public", "/v3/api-docs/admin")));
    }

    @Test
    void shouldNotExposeAdminPathsInDefaultDocument() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['/api/auth/register']").exists())
            .andExpect(jsonPath("$.paths['/api/auth/logout'].post.summary").value("Log out"))
            .andExpect(jsonPath("$.paths['/api/admin/organizations']").doesNotExist())
            .andExpect(jsonPath("$.paths['/api/admin/organizations/{organizationId}/suspend']").doesNotExist());
    }
}
