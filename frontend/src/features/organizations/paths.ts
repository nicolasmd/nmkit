/** Route param holding the active organization in workspace URLs. */
export const ORGANIZATION_PARAM = "organizationId"

/** URL of a workspace page of an organization: organizationPath("o1", "members") → /app/o1/members. */
export function organizationPath(organizationId: string, section = ""): string {
  const base = `/app/${encodeURIComponent(organizationId)}`
  return section ? `${base}/${section}` : base
}
