import { api, unwrap } from "@/shared/api/client"
import type { components } from "@/shared/api/schema"

export type MyOrganization = components["schemas"]["MyOrganization"]
export type CreateOrganizationRequest = components["schemas"]["CreateOrganizationRequest"]

export const organizationsApi = {
  /** Organizations the user is an active member of, with their role in each. */
  async listMine(): Promise<MyOrganization[]> {
    const { organizations } = await unwrap(api.GET("/api/organizations"))
    return organizations ?? []
  },

  /** Requires a verified email (403 otherwise). The new organization starts INACTIVE. */
  create: (body: CreateOrganizationRequest) => unwrap(api.POST("/api/organizations", { body })),
}
