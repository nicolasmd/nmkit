import type { RouteObject } from "react-router"

import { requireOrganizationAccess } from "@/features/access"
import { ORGANIZATION_PARAM, redirectToActiveOrganization } from "@/features/organizations"
import { WorkspaceLayout } from "@/layouts/workspace/WorkspaceLayout"
import { DashboardPage } from "@/pages/workspace/DashboardPage"
import { MembersPage } from "@/pages/workspace/MembersPage"
import { SettingsPage } from "@/pages/workspace/SettingsPage"
import { isFeatureEnabled } from "@/shared/config/app-config"
import { page } from "@/shared/lib/route-handle"

/**
 * Workspace of the organizations' users: /app/:organizationId/...
 * The organization comes from the URL; the loader checks the user belongs to it.
 */
export const workspaceRoutes: RouteObject[] = [
  { path: "/app", loader: redirectToActiveOrganization },
  {
    path: `/app/:${ORGANIZATION_PARAM}`,
    loader: requireOrganizationAccess,
    element: <WorkspaceLayout />,
    children: [
      { index: true, handle: page("Overview"), element: <DashboardPage /> },
      ...(isFeatureEnabled("members")
        ? [{ path: "members", handle: page("Members"), element: <MembersPage /> }]
        : []),
      { path: "settings", handle: page("Settings"), element: <SettingsPage /> },
    ],
  },
]
