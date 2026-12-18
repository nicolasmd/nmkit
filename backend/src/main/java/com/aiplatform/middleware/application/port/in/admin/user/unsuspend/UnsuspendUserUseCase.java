package com.aiplatform.middleware.application.port.in.admin.user.unsuspend;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;

/** Lifts the suspension of an account. The user is notified by email. */
public interface UnsuspendUserUseCase {

    UserDetailView execute(AdminUserCommand command);
}
