package com.aiplatform.middleware.application.port.out.user;

import java.util.Optional;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * Signed, stateless token of the unsubscribe link in marketing emails.
 * Nothing is stored: the signature proves the token was issued by the
 * platform for this user. It does not expire (old emails must keep working).
 */
public interface UnsubscribeTokenSigner {

    String sign(UserId userId);

    /** @return the user the token was issued for, or empty if it is malformed or forged */
    Optional<UserId> verify(String token);
}
