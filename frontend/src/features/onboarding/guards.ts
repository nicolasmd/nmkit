import { redirect, type LoaderFunctionArgs } from "react-router"

import { loadSessionUser } from "@/features/auth"
import { myOrganizationsQuery } from "@/features/organizations"
import { queryClient } from "@/shared/api/query-client"

/** Query param that opens onboarding on the organization step, to add one more. */
export const NEW_ORGANIZATION_PARAM = "new-organization"

/** Where a member goes to create another organization. */
export const newOrganizationPath = `/onboarding?${NEW_ORGANIZATION_PARAM}`

/** Loader of onboarding: done once the user has an organization, unless they are adding one. */
export async function redirectIfOnboarded({ request }: LoaderFunctionArgs) {
  if (!(await loadSessionUser())) return null
  if (new URL(request.url).searchParams.has(NEW_ORGANIZATION_PARAM)) return null

  const organizations = await queryClient.ensureQueryData(myOrganizationsQuery)
  if (organizations.length > 0) throw redirect("/app")
  return null
}
