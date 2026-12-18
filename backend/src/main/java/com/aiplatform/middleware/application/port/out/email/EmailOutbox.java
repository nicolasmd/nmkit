package com.aiplatform.middleware.application.port.out.email;

/**
 * Queues an email for asynchronous delivery.
 *
 * <p>Must be called inside the use case's transaction: the message is stored
 * with the business change and only sent once that change is committed.
 * A rollback discards it; an SMTP outage delays it but never fails the use case.
 */
public interface EmailOutbox {

    void enqueue(EmailMessage message);
}
