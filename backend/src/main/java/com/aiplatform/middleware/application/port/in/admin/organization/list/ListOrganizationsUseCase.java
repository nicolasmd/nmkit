package com.aiplatform.middleware.application.port.in.admin.organization.list;

/**
 * Lists every organization of the platform (platform administrators only).
 */
public interface ListOrganizationsUseCase {

    ListOrganizationsResult execute(ListOrganizationsQuery query);
}
