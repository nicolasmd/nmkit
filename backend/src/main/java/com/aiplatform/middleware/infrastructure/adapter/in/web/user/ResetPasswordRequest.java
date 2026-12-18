package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Token from the password reset link and new password")
public record ResetPasswordRequest(

    @Schema(description = "The `token` query parameter of the reset link", example = "q3mVZ0f8a1Xk2b9-JcLwR7tYp4sN6uEhD5gK0oIiA2M")
    @NotBlank
    @Size(max = 200)
    String token,

    @Schema(description = "New password, at least 12 characters", example = "new-horse-battery-staple", format = "password")
    @NotBlank
    @Size(min = 12)
    String newPassword

) {

    /** The token is a one-time secret: never print it, nor the password. */
    @Override
    public String toString() {
        return "ResetPasswordRequest[token=****, newPassword=****]";
    }
}
