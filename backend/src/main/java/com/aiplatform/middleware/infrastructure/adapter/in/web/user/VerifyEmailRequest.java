package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Token from the verification link sent by email")
public record VerifyEmailRequest(

    @Schema(description = "The `token` query parameter of the verification link", example = "q3mVZ0f8a1Xk2b9-JcLwR7tYp4sN6uEhD5gK0oIiA2M")
    @NotBlank
    @Size(max = 200)
    String token

) {

    /** The token is a one-time secret: never print it. */
    @Override
    public String toString() {
        return "VerifyEmailRequest[token=****]";
    }
}
