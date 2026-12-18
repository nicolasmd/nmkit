package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "New email address and current password of the current user")
public record ChangeEmailRequest(

    @Schema(description = "New email address; a confirmation link is sent there", example = "jane.doe@new-company.com")
    @NotBlank
    @Size(max = 255)
    // Same rule as the domain Email, so an accepted value never fails later
    @Email(regexp = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$")
    String newEmail,

    @Schema(description = "Current password", example = "correct-horse-battery", format = "password")
    @NotBlank
    String currentPassword

) {

    /** Never print the password (logs, exception messages...). */
    @Override
    public String toString() {
        return "ChangeEmailRequest[newEmail=" + newEmail + ", currentPassword=****]";
    }
}
