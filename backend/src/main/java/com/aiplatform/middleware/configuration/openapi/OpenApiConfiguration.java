package com.aiplatform.middleware.configuration.openapi;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "AI Agents Platform API",
        version = "0.1.0",
        description = """
            REST API of the AI Agents Platform.
            Manages users, organizations,
            e-commerce websites and AI agents.
            """
    )
)
public class OpenApiConfiguration {

    private static final String ADMIN_PATHS = "/api/admin/**";

    private static final String PROBLEM_JSON = "application/problem+json";
    private static final String PROBLEM_DETAIL_REF = "#/components/schemas/ProblemDetail";

    /**
     * The ungrouped document (/v3/api-docs) is still served next to the
     * groups: make it identical to the public one (no admin paths, logout
     * documented). Plain OpenApiCustomizer beans only apply to it, not to groups.
     */
    @Bean
    public OpenApiCustomizer defaultDocumentCustomizer() {
        OpenApiCustomizer logout = logoutEndpointCustomizer();
        return openApi -> {
            if (openApi.getPaths() != null) {
                openApi.getPaths().keySet().removeIf(path -> path.startsWith("/api/admin/"));
            }
            logout.customise(openApi);
        };
    }

    /**
     * Public API documentation (/v3/api-docs/public): everything except the
     * platform administration endpoints.
     */
    @Bean
    public GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
            .group("public")
            .displayName("Public API")
            .pathsToMatch("/api/**")
            .pathsToExclude(ADMIN_PATHS)
            .addOpenApiCustomizer(logoutEndpointCustomizer())
            .build();
    }

    /**
     * Platform administration documentation (/v3/api-docs/admin), kept apart
     * from the public API. Can be turned off with
     * {@code app.openapi.admin-group.enabled=false}.
     */
    @Bean
    @ConditionalOnProperty(name = "app.openapi.admin-group.enabled", havingValue = "true", matchIfMissing = true)
    public GroupedOpenApi adminApi() {
        return GroupedOpenApi.builder()
            .group("admin")
            .displayName("Platform administration")
            .pathsToMatch(ADMIN_PATHS)
            .build();
    }

    /**
     * Documents POST /api/auth/logout.
     * Logout is handled by Spring Security's LogoutFilter (see
     * UserSecurityConfiguration), not by a controller, so springdoc cannot
     * discover it and it has to be added by hand.
     */
    private static OpenApiCustomizer logoutEndpointCustomizer() {
        return openApi -> {
            Operation logout = new Operation()
                .addTagsItem("Authentication")
                .operationId("logout")
                .summary("Log out")
                .description("""
                    Invalidates the current session and clears the authentication.
                    Succeeds even when no session is open.
                    Requires a valid CSRF token (see GET /api/auth/csrf).
                    """)
                .responses(new ApiResponses()
                    .addApiResponse("204", new ApiResponse()
                        .description("Logged out, session invalidated"))
                    .addApiResponse("403", new ApiResponse()
                        .description("Missing or invalid CSRF token")
                        .content(problemContent())));

            openApi.path("/api/auth/logout", new PathItem().post(logout));
        };
    }

    private static Content problemContent() {
        return new Content().addMediaType(
            PROBLEM_JSON,
            new MediaType().schema(new Schema<>().$ref(PROBLEM_DETAIL_REF))
        );
    }
}
