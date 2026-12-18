/**
 * The last organization the user worked in, remembered per browser so that
 * `/app` reopens it. The URL stays the source of truth for the active organization:
 * this is only a hint for the redirect.
 * Storage may be unavailable (private window, blocked site data): the hint is then lost.
 */
const STORAGE_KEY = "lastOrganizationId"

export function readLastOrganizationId(): string | null {
  try {
    return localStorage.getItem(STORAGE_KEY)
  } catch {
    return null
  }
}

export function rememberLastOrganization(id: string) {
  try {
    localStorage.setItem(STORAGE_KEY, id)
  } catch {
    // Not persisted: `/app` falls back to the first organization.
  }
}
