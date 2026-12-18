import { redirect } from "react-router"

import { type CurrentUser, loadSessionUser } from "@/features/auth"

/**
 * Platform permissions: what a user may do across the whole platform, whatever
 * organization they work in. They come from the identity alone (`GET /api/auth/me`),
 * never from the active organization.
 *
 * The backend has a single platform role today (PLATFORM_ADMIN, exposed as
 * `platformAdmin`). Every check goes through this module, so adding roles
 * (e.g. support) only changes this file.
 */
export function hasPlatformAccess(user: CurrentUser | null | undefined): boolean {
  return user?.platformAdmin === true
}

/**
 * Loader of the platform space: a user without platform access goes back to the workspace.
 * Hiding is a convenience only: every admin endpoint is checked by the backend.
 */
export async function requirePlatformAccess() {
  const user = await loadSessionUser()
  if (!user) return null // requireSession redirects to login.
  if (!hasPlatformAccess(user)) throw redirect("/app")
  return null
}
