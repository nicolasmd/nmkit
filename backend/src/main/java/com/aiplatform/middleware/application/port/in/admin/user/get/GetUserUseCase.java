package com.aiplatform.middleware.application.port.in.admin.user.get;

import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;

/** Detail of one user, with their organizations (platform administrators only). */
public interface GetUserUseCase {

    UserDetailView execute(GetUserQuery query);
}
