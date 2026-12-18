import { queryOptions, useMutation, useQuery, useQueryClient } from "@tanstack/react-query"

import { organizationsApi } from "./organizations.api"

export const organizationKeys = {
  all: ["organizations"] as const,
  mine: ["organizations", "mine"] as const,
  /**
   * Root key of every query that reads data of one organization (members, invitations…).
   * Org-scoped queries MUST start with it: switching organization then never mixes
   * cached data, and one organization's cache can be invalidated at once.
   */
  scoped: (organizationId: string) => ["organizations", "scoped", organizationId] as const,
}

/** The user's organizations; shared by hooks and route loaders. */
export const myOrganizationsQuery = queryOptions({
  queryKey: organizationKeys.mine,
  queryFn: organizationsApi.listMine,
})

export function useMyOrganizations() {
  return useQuery(myOrganizationsQuery)
}

export function useCreateOrganization() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: organizationsApi.create,
    // Awaited so the guard of the next page sees the new organization.
    onSuccess: () => queryClient.invalidateQueries({ queryKey: organizationKeys.mine }),
  })
}
