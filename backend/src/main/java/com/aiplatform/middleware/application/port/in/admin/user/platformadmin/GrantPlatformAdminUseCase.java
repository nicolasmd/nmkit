package com.aiplatform.middleware.application.port.in.admin.user.platformadmin;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;

/** Makes an active user a platform administrator. The user is notified by email. */
public interface GrantPlatformAdminUseCase {

    UserDetailView execute(AdminUserCommand command);
}
