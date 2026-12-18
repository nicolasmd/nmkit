package com.aiplatform.middleware.application.port.in.admin.organization.get;

import com.aiplatform.middleware.application.port.in.admin.organization.OrganizationDetailView;

/**
 * Detail of one organization with its members and pending invitations
 * (platform administrators only).
 */
public interface GetOrganizationDetailsUseCase {

    OrganizationDetailView execute(GetOrganizationDetailsQuery query);
}
