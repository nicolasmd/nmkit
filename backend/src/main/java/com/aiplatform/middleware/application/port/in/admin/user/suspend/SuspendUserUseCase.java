package com.aiplatform.middleware.application.port.in.admin.user.suspend;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;

/** Suspends an account: it can no longer log in and its sessions are closed. The user is notified by email. */
public interface SuspendUserUseCase {

    UserDetailView execute(AdminUserCommand command);
}
