package com.aiplatform.middleware.application.port.in.user.emailpreferences;

/** The logged-in user changes which optional emails they receive. */
public interface UpdateEmailPreferencesUseCase {

    void execute(UpdateEmailPreferencesCommand command);
}
