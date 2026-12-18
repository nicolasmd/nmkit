import { Navigate, Outlet } from "react-router"

import { useMe } from "../api/auth.queries"

/**
 * Wraps protected routes. The `requireSession` loader checks the session on
 * navigation; this component reacts when it is lost while a page is open
 * (logout, or a 401 from any call).
 */
export function SessionBoundary() {
  const { data: user } = useMe()

  if (user === null) return <Navigate to="/login" replace />
  return <Outlet />
}
