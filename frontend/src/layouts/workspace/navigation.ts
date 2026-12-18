import { LayoutDashboardIcon, SettingsIcon, UsersIcon } from "lucide-react"

import { organizationPath } from "@/features/organizations"
import type { NavItem } from "@/shared/components/sidebar-nav"
import { type FeatureFlag, isFeatureEnabled } from "@/shared/config/app-config"

interface WorkspaceNavEntry extends Omit<NavItem, "to" | "end"> {
  /** Section under /app/:organizationId ("" for the dashboard). */
  section: string
  /** Shown only when this feature is enabled in the app config. */
  feature?: FeatureFlag
}

/** Pages of the workspace; add an entry here when a page joins the navigation. */
const entries: WorkspaceNavEntry[] = [
  { section: "", label: "Overview", icon: LayoutDashboardIcon },
  { section: "members", label: "Members", icon: UsersIcon, feature: "members" },
  { section: "settings", label: "Settings", icon: SettingsIcon },
]

export function workspaceNavigation(organizationId: string): NavItem[] {
  return entries
    .filter(({ feature }) => !feature || isFeatureEnabled(feature))
    .map(({ section, label, icon }) => ({
      to: organizationPath(organizationId, section),
      label,
      icon,
      end: section === "",
    }))
}
