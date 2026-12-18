package com.aiplatform.middleware.application.port.in.admin.user.list;

/** Lists and searches the users of the platform (platform administrators only). */
public interface ListUsersUseCase {

    ListUsersResult execute(ListUsersQuery query);
}
