package com.aiplatform.middleware.infrastructure.adapter.in.web.email;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aiplatform.middleware.application.port.in.user.unsubscribe.UnsubscribeFromMarketingEmailsCommand;
import com.aiplatform.middleware.application.port.in.user.unsubscribe.UnsubscribeFromMarketingEmailsUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Public endpoints reached from emails, without a session.
 * The path is referenced by {@code ThymeleafEmailRenderer} (List-Unsubscribe header).
 */
@Tag(name = "Email", description = "Endpoints reached from links in emails")
@RestController
@RequestMapping("/api/public/email")
public class EmailUnsubscribeController {

    private final UnsubscribeFromMarketingEmailsUseCase unsubscribeUseCase;

    public EmailUnsubscribeController(UnsubscribeFromMarketingEmailsUseCase unsubscribeUseCase) {
        this.unsubscribeUseCase = unsubscribeUseCase;
    }

    @Operation(
        summary = "Unsubscribe from marketing emails",
        description = """
            Opts the user out of marketing emails (onboarding sequence) with the \
            signed token of the link in the email. Transactional emails \
            (verification, security) are still sent.

            Called by the frontend page `<frontend>/unsubscribe?token=...`, and \
            directly by mail clients through the `List-Unsubscribe` header \
            (RFC 8058 one-click: POST with the form body `List-Unsubscribe=One-Click`).

            Public and without CSRF token: mail clients have neither session nor \
            token. Idempotent: `204` if already unsubscribed.
            """
    )
    @ApiResponse(responseCode = "204", description = "Unsubscribed (or already unsubscribed)")
    @ApiResponse(responseCode = "400", description = "Missing, malformed or forged token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/unsubscribe")
    public ResponseEntity<Void> unsubscribe(
        @Parameter(description = "Signed token from the unsubscribe link")
        @RequestParam("token") String token
    ) {
        unsubscribeUseCase.execute(new UnsubscribeFromMarketingEmailsCommand(token));
        return ResponseEntity.noContent().build();
    }
}
