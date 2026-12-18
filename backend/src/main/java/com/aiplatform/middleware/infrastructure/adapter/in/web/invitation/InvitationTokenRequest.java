package com.aiplatform.middleware.infrastructure.adapter.in.web.invitation;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The token travels in the body, not in the URL, so it does not end up in access logs. */
@Schema(description = "Token of an invitation link")
public record InvitationTokenRequest(
    @Schema(description = "Value of the token parameter of the link received by email", example = "Q2hhbmdlTWUtVGhpc0lzQW5FeGFtcGxlVG9rZW4")
    @NotBlank
    @Size(max = 200)
    String token
) {
    @Override
    public String toString() {
        return "InvitationTokenRequest[token=***]";
    }
}
