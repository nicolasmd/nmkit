import { redirect, type LoaderFunctionArgs } from "react-router"

import { loadSessionUser } from "@/features/auth"
import {
  type MyOrganization,
  myOrganizationsQuery,
  ORGANIZATION_PARAM,
  rememberLastOrganization,
} from "@/features/organizations"
import { queryClient } from "@/shared/api/query-client"

/**
 * Organization permissions: what a user may do in ONE organization, from their
 * membership role in it (`MyOrganization.role`). Always evaluated against an explicit
 * membership, never against a global "current role".
 */
export type OrganizationRole = NonNullable<MyOrganization["role"]>

export function hasOrganizationRole(
  membership: Pick<MyOrganization, "role"> | null | undefined,
  ...roles: OrganizationRole[]
): boolean {
  return !!membership?.role && roles.includes(membership.role)
}

/** Administrators manage the organization: members, invitations, settings. */
export function canManageOrganization(membership: Pick<MyOrganization, "role"> | null | undefined) {
  return hasOrganizationRole(membership, "ADMIN")
}

/**
 * Loader of the workspace (`/app/:organizationId`): the user must be an active member
 * of the organization in the URL, otherwise `/app` picks one they belong to.
 * Remembers the organization for the next visit to `/app`.
 */
export async function requireOrganizationAccess({ params }: LoaderFunctionArgs) {
  if (!(await loadSessionUser())) return null // requireSession redirects to login.

  const organizations = await queryClient.ensureQueryData(myOrganizationsQuery)
  const organizationId = params[ORGANIZATION_PARAM]
  if (!organizationId || !organizations.some((item) => item.id === organizationId)) {
    throw redirect("/app")
  }

  rememberLastOrganization(organizationId)
  return null
}
