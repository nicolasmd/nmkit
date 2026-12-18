import { redirect } from "react-router"

import { queryClient } from "@/shared/api/query-client"

import { meQuery } from "./api/auth.queries"

/** Loader of protected routes: no session, no page. */
export async function requireSession() {
  const user = await queryClient.ensureQueryData(meQuery)
  if (!user) throw redirect("/login")
  return null
}

/** Loader of the login and signup pages: a logged-in user goes straight to the app. */
export async function redirectIfAuthenticated() {
  // If the session check itself fails (backend down), still show the login page.
  const user = await queryClient.ensureQueryData(meQuery).catch(() => null)
  if (user) throw redirect("/app")
  return null
}

/**
 * The session user for loaders nested under `requireSession`, or null when there is none.
 * Loaders run in parallel: a nested loader returns early on null and lets
 * `requireSession` redirect to login.
 */
export function loadSessionUser() {
  return queryClient.ensureQueryData(meQuery)
}
