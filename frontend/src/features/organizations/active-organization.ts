import { useParams } from "react-router"

import type { MyOrganization } from "./api/organizations.api"
import { useMyOrganizations } from "./api/organizations.queries"
import { ORGANIZATION_PARAM } from "./paths"

/** The organization of the current workspace URL, or undefined when the user is not (or no longer) a member. */
export function useOptionalActiveOrganization(): MyOrganization | undefined {
  const organizationId = useParams()[ORGANIZATION_PARAM]
  const { data: organizations = [] } = useMyOrganizations()
  return organizations.find((item) => item.id === organizationId)
}

/**
 * The organization of the current workspace URL (`/app/:organizationId/...`) and the user's role in it.
 * Only valid inside <ActiveOrganizationBoundary>, which the workspace layout renders:
 * components below it never see a missing organization.
 */
export function useActiveOrganization(): MyOrganization {
  const organization = useOptionalActiveOrganization()
  if (!organization) {
    throw new Error("useActiveOrganization must be used inside <ActiveOrganizationBoundary>")
  }
  return organization
}
