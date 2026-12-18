import { redirect } from "react-router"

import { loadSessionUser } from "@/features/auth"
import { queryClient } from "@/shared/api/query-client"

import { myOrganizationsQuery } from "./api/organizations.queries"
import { readLastOrganizationId } from "./last-organization"
import { organizationPath } from "./paths"

/**
 * Loader of `/app`: opens the last organization used in this browser, else the first one.
 * A user without an organization goes through onboarding first.
 * Nested under `requireSession`, which handles a missing session.
 */
export async function redirectToActiveOrganization() {
  if (!(await loadSessionUser())) return null

  const organizations = await queryClient.ensureQueryData(myOrganizationsQuery)
  const lastId = readLastOrganizationId()
  const target = organizations.find((item) => item.id === lastId) ?? organizations[0]

  if (!target?.id) throw redirect("/onboarding")
  throw redirect(organizationPath(target.id))
}
