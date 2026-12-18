import { LayoutDashboardIcon } from "lucide-react"

import type { NavItem } from "@/shared/components/sidebar-nav"

/**
 * Pages of the platform space; add an entry here when a page joins the navigation.
 * Planned, backed by /api/admin/*: users, organizations, onboarding emails, audit log.
 */
export const platformNavigation: NavItem[] = [
  { to: "/platform", label: "Overview", icon: LayoutDashboardIcon, end: true },
]
