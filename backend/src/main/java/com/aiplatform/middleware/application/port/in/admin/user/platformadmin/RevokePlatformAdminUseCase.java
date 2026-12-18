package com.aiplatform.middleware.application.port.in.admin.user.platformadmin;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;

/** Removes the platform administrator role. The user is notified by email. */
public interface RevokePlatformAdminUseCase {

    UserDetailView execute(AdminUserCommand command);
}
