package com.aiplatform.middleware.infrastructure.adapter.in.web.security;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@Tag(name = "Authentication", description = "Registration, login and CSRF token endpoints")
@RestController
@RequestMapping("/api/auth")
public class CsrfController {

    @Operation(
        summary = "Get a CSRF token",
        description = """
            Issues the CSRF token in the XSRF-TOKEN cookie.
            Call this endpoint before any POST, PUT, PATCH or DELETE request,
            then send the cookie value back in the X-XSRF-TOKEN header.
            """
    )
    @ApiResponse(responseCode = "204", description = "CSRF token issued in the XSRF-TOKEN cookie")
    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(@Parameter(hidden = true) CsrfToken csrfToken) {
        csrfToken.getToken();

        return ResponseEntity.noContent().build();
    }
}