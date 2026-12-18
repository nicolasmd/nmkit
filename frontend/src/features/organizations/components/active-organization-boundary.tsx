import type { ReactNode } from "react"
import { Navigate } from "react-router"

import { useOptionalActiveOrganization } from "../active-organization"

/**
 * Renders its children only while the user belongs to the organization in the URL.
 * The `requireOrganizationAccess` loader checks it on navigation; this component
 * reacts when the membership disappears while a page is open (refetched list).
 */
export function ActiveOrganizationBoundary({ children }: { children: ReactNode }) {
  const organization = useOptionalActiveOrganization()

  if (!organization) return <Navigate to="/app" replace />
  return children
}
