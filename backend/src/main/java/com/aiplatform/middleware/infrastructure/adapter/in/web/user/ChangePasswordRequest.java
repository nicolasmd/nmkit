package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Current password and new password of the current user")
public record ChangePasswordRequest(

    @Schema(description = "Current password", example = "correct-horse-battery", format = "password")
    @NotBlank
    String currentPassword,

    @Schema(description = "New password, at least 12 characters", example = "new-horse-battery-staple", format = "password")
    @NotBlank
    @Size(min = 12)
    String newPassword

) {

    /** Never print the passwords (logs, exception messages...). */
    @Override
    public String toString() {
        return "ChangePasswordRequest[currentPassword=****, newPassword=****]";
    }
}
